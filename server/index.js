const path = require('path');
const crypto = require('crypto');
const express = require('express');
const cookieParser = require('cookie-parser');
const { google } = require('googleapis');

const app = express();
app.set('trust proxy', 1);
const PORT = process.env.PORT || 3000;
const SESSION_SECRET = process.env.SESSION_SECRET || crypto.randomBytes(32).toString('hex');
const COOKIE_KEY = crypto.createHash('sha256').update(SESSION_SECRET).digest();

app.use(express.json({ limit: '1mb' }));
app.use(cookieParser(SESSION_SECRET));

// Stateless AES-256-GCM encrypted cookie session so logins survive Railway redeploys
function sealSession(obj) {
  const iv = crypto.randomBytes(12);
  const cipher = crypto.createCipheriv('aes-256-gcm', COOKIE_KEY, iv);
  const enc = Buffer.concat([cipher.update(JSON.stringify(obj), 'utf8'), cipher.final()]);
  const tag = cipher.getAuthTag();
  return Buffer.concat([iv, tag, enc]).toString('base64url');
}

function unsealSession(token) {
  if (!token || typeof token !== 'string') return null;
  try {
    const buf = Buffer.from(token, 'base64url');
    const iv = buf.subarray(0, 12);
    const tag = buf.subarray(12, 28);
    const enc = buf.subarray(28);
    const decipher = crypto.createDecipheriv('aes-256-gcm', COOKIE_KEY, iv);
    decipher.setAuthTag(tag);
    const json = Buffer.concat([decipher.update(enc), decipher.final()]).toString('utf8');
    return JSON.parse(json);
  } catch (_) {
    return null;
  }
}

function getOAuthClient(req) {
  const clientId = process.env.GOOGLE_CLIENT_ID;
  const clientSecret = process.env.GOOGLE_CLIENT_SECRET;
  if (!clientId || !clientSecret) return null;
  const proto = req.headers['x-forwarded-proto'] || req.protocol || 'https';
  const host = req.headers['x-forwarded-host'] || req.get('host');
  const redirectUri = process.env.GOOGLE_REDIRECT_URI || `${proto}://${host}/api/auth/google/callback`;
  return new google.auth.OAuth2(clientId, clientSecret, redirectUri);
}

function getSessionTokens(req) {
  const raw = req.cookies && req.cookies.warmap_sess;
  return unsealSession(raw);
}

app.get('/api/health', (req, res) => {
  res.json({
    ok: true,
    oauthConfigured: Boolean(process.env.GOOGLE_CLIENT_ID && process.env.GOOGLE_CLIENT_SECRET),
    signedIn: Boolean(getSessionTokens(req)),
  });
});

app.get('/api/auth/google', (req, res) => {
  const oauth2 = getOAuthClient(req);
  if (!oauth2) {
    return res.status(501).send('Google OAuth not configured. Set GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET in Railway Variables.');
  }
  const url = oauth2.generateAuthUrl({
    access_type: 'offline',
    prompt: 'consent',
    scope: [
      'https://www.googleapis.com/auth/spreadsheets',
      'https://www.googleapis.com/auth/drive.file',
      'https://www.googleapis.com/auth/userinfo.email',
    ],
  });
  res.redirect(url);
});

app.get('/api/auth/google/callback', async (req, res) => {
  const oauth2 = getOAuthClient(req);
  if (!oauth2 || !req.query.code) return res.redirect('/?auth=error');
  try {
    const { tokens } = await oauth2.getToken(String(req.query.code));
    oauth2.setCredentials(tokens);
    let email = '';
    try {
      const oauth2Api = google.oauth2({ version: 'v2', auth: oauth2 });
      const info = await oauth2Api.userinfo.get();
      email = info.data.email || '';
    } catch (_) {}
    const sealed = sealSession({ tokens, email });
    res.cookie('warmap_sess', sealed, {
      httpOnly: true,
      sameSite: 'lax',
      secure: process.env.NODE_ENV === 'production',
      maxAge: 30 * 24 * 60 * 60 * 1000,
    });
    res.redirect('/?auth=ok');
  } catch (err) {
    res.redirect('/?auth=error');
  }
});

app.get('/api/auth/me', (req, res) => {
  const sess = getSessionTokens(req);
  res.json({ signedIn: Boolean(sess), email: sess ? sess.email : null });
});

app.post('/api/auth/logout', (req, res) => {
  res.clearCookie('warmap_sess');
  res.clearCookie('warmap_sid');
  res.json({ ok: true });
});

// 2-Way Sheet Write Endpoint (used automatically when signed in via Google OAuth)
app.post('/api/sheet/write', async (req, res) => {
  const sess = getSessionTokens(req);
  const oauth2 = getOAuthClient(req);
  if (!sess || !oauth2) {
    return res.status(401).json({ ok: false, error: 'Not signed in with Google' });
  }
  oauth2.setCredentials(sess.tokens);
  const sheets = google.sheets({ version: 'v4', auth: oauth2 });
  const { sheetId, action, month, monthShort, day, text, done, days, hex } = req.body || {};
  if (!sheetId) return res.status(400).json({ ok: false, error: 'Missing sheetId' });

  const tabNames = ['JAN', 'FEB', 'MAR', 'APR', 'MAY', 'JUN', 'JUL', 'AUG', 'SEP', 'OCT', 'NOV', 'DEC'];
  const tabName = tabNames[month] || monthShort;

  try {
    if (action === 'addTask' || action === 'toggleTask') {
      const resp = await sheets.spreadsheets.values.get({
        spreadsheetId: sheetId,
        range: `${tabName}!A1:N50`,
      });
      const rows = resp.data.values || [];
      const dayRows = [4, 12, 20, 28, 36, 44];
      const dayCols = [1, 3, 5, 7, 9, 11, 13];
      let targetR = -1, targetC = -1;
      for (const r of dayRows) {
        const row = rows[r - 1] || [];
        for (const c of dayCols) {
          if (r === 44 && c > 3) continue;
          if (Number(row[c - 1]) === Number(day)) {
            targetR = r;
            targetC = c;
            break;
          }
        }
        if (targetR !== -1) break;
      }
      if (targetR === -1) return res.status(404).json({ ok: false, error: 'Day not found in sheet' });

      const colLetter = String.fromCharCode(64 + targetC);
      if (action === 'addTask' && targetR < 44) {
        const cleanNew = String(text || '').trim();
        let alreadyExists = false;
        let firstEmptyR = -1;
        for (let offset = 1; offset <= 7; offset++) {
          const rIdx = targetR + offset;
          const curVal = ((rows[rIdx - 1] || [])[targetC - 1] || '').trim();
          if (curVal === cleanNew && cleanNew) { alreadyExists = true; break; }
          if (!curVal && firstEmptyR === -1) firstEmptyR = rIdx;
        }
        if (!alreadyExists && firstEmptyR !== -1 && cleanNew) {
          await sheets.spreadsheets.values.update({
            spreadsheetId: sheetId,
            range: `${tabName}!${colLetter}${firstEmptyR}`,
            valueInputOption: 'USER_ENTERED',
            requestBody: { values: [[cleanNew]] },
          });
        }
      } else if (action === 'toggleTask' && targetR < 44) {
        const meta = await sheets.spreadsheets.get({ spreadsheetId: sheetId });
        const sh = (meta.data.sheets || []).find(s => s.properties.title === tabName);
        if (sh) {
          for (let offset = 1; offset <= 7; offset++) {
            const rIdx = targetR + offset;
            const curVal = ((rows[rIdx - 1] || [])[targetC - 1] || '').trim();
            if (curVal === String(text || '').trim()) {
              await sheets.spreadsheets.batchUpdate({
                spreadsheetId: sheetId,
                requestBody: {
                  requests: [{
                    repeatCell: {
                      range: {
                        sheetId: sh.properties.sheetId,
                        startRowIndex: rIdx - 1,
                        endRowIndex: rIdx,
                        startColumnIndex: targetC - 1,
                        endColumnIndex: targetC,
                      },
                      cell: { userEnteredFormat: { textFormat: { strikethrough: Boolean(done) } } },
                      fields: 'userEnteredFormat.textFormat.strikethrough',
                    },
                  }],
                },
              });
              break;
            }
          }
        }
      }
    } else if (action === 'addObjective') {
      const resp = await sheets.spreadsheets.values.get({
        spreadsheetId: sheetId,
        range: `${tabName}!E45:E55`,
      });
      const rows = resp.data.values || [];
      let nextR = 45 + rows.length;
      for (let i = 0; i < rows.length; i++) {
        if (!String((rows[i] || [])[0] || '').trim()) {
          nextR = 45 + i;
          break;
        }
      }
      await sheets.spreadsheets.values.update({
        spreadsheetId: sheetId,
        range: `${tabName}!E${nextR}`,
        valueInputOption: 'USER_ENTERED',
        requestBody: { values: [[text || '']] },
      });
    } else if (action === 'colorDays' && Array.isArray(days)) {
      const meta = await sheets.spreadsheets.get({ spreadsheetId: sheetId });
      const dash = (meta.data.sheets || []).find(s => /^(dashboard|yearly)$/i.test(s.properties.title));
      if (dash) {
        const valsResp = await sheets.spreadsheets.values.get({
          spreadsheetId: sheetId,
          range: `${dash.properties.title}!D5:X31`,
        });
        const grid = valsResp.data.values || [];
        const cleanHex = (!hex || hex === 'transparent') ? '#ffffff' : hex.replace('#', '');
        const color = {
          red: parseInt(cleanHex.slice(0, 2), 16) / 255,
          green: parseInt(cleanHex.slice(2, 4), 16) / 255,
          blue: parseInt(cleanHex.slice(4, 6), 16) / 255,
        };
        const qRows = [5, 12, 19, 26];
        const requests = [];
        for (const item of days) {
          const q = Math.floor(item.m / 3);
          const mInQ = item.m % 3;
          const startR = qRows[q];
          const startC = 4 + mInQ * 7;
          for (let rr = 0; rr < 6; rr++) {
            const row = grid[startR - 5 + rr] || [];
            for (let cc = 0; cc < 7; cc++) {
              if (Number(row[startC - 4 + cc]) === Number(item.day)) {
                requests.push({
                  repeatCell: {
                    range: {
                      sheetId: dash.properties.sheetId,
                      startRowIndex: startR - 1 + rr,
                      endRowIndex: startR + rr,
                      startColumnIndex: startC - 1 + cc,
                      endColumnIndex: startC + cc,
                    },
                    cell: { userEnteredFormat: { backgroundColor: color } },
                    fields: 'userEnteredFormat.backgroundColor',
                  },
                });
              }
            }
          }
        }
        if (requests.length) {
          await sheets.spreadsheets.batchUpdate({
            spreadsheetId: sheetId,
            requestBody: { requests },
          });
        }
      }
    }
    res.json({ ok: true });
  } catch (err) {
    res.status(500).json({ ok: false, error: err.message });
  }
});

// Serve the War Map v3 web app
app.use(express.static(path.join(__dirname, '..', 'docs', 'v3')));
app.get('*', (req, res) => {
  res.sendFile(path.join(__dirname, '..', 'docs', 'v3', 'index.html'));
});

app.listen(PORT, () => {
  console.log(`War Map server listening on port ${PORT}`);
});
