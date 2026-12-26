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
  const authHdr = req.headers && req.headers.authorization;
  if (authHdr && authHdr.startsWith('Bearer ')) {
    const bearer = authHdr.slice(7).trim();
    const unsealed = unsealSession(bearer);
    if (unsealed) return unsealed;
  }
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
  const isMobile = req.query.mobile === '1';
  const url = oauth2.generateAuthUrl({
    access_type: 'offline',
    prompt: 'consent',
    state: isMobile ? 'mobile' : 'web',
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
    if (req.query.state === 'mobile') {
      const deepLink = `warmap://auth?token=${encodeURIComponent(sealed)}&email=${encodeURIComponent(email)}`;
      return res.send(`<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><title>War Map Sign-In</title><style>body{background:#120f0b;color:#f5ede0;font-family:-apple-system,sans-serif;display:flex;flex-direction:column;align-items:center;justify-content:center;min-height:100vh;margin:0;padding:24px;text-align:center}a{display:inline-block;margin-top:16px;padding:14px 24px;border-radius:12px;background:#e06438;color:#fff;font-weight:700;text-decoration:none}</style></head><body><h2>Signed in to War Map</h2><p>Returning to the app…</p><a href="${deepLink}">Open War Map App →</a><script>window.location.href=${JSON.stringify(deepLink)};</script></body></html>`);
    }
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

const sheetWriteLocks = new Map();
function withSheetLock(sheetId, fn) {
  const prev = sheetWriteLocks.get(sheetId) || Promise.resolve();
  const next = prev.catch(() => {}).then(fn);
  sheetWriteLocks.set(sheetId, next);
  next.finally(() => {
    if (sheetWriteLocks.get(sheetId) === next) sheetWriteLocks.delete(sheetId);
  });
  return next;
}

function attachTokenRefresh(oauth2, sess, res) {
  oauth2.setCredentials(sess.tokens);
  oauth2.on('tokens', (newTokens) => {
    const merged = { ...sess.tokens, ...newTokens };
    sess.tokens = merged;
    if (!res.headersSent) {
      res.cookie('warmap_sess', sealSession({ tokens: merged, email: sess.email }), {
        httpOnly: true,
        sameSite: 'lax',
        secure: process.env.NODE_ENV === 'production',
        maxAge: 30 * 24 * 60 * 60 * 1000,
      });
    }
  });
}

function rgbObjToHex(c) {
  if (!c) return null;
  const r = Math.round((c.red || 0) * 255);
  const g = Math.round((c.green || 0) * 255);
  const b = Math.round((c.blue || 0) * 255);
  return '#' + [r, g, b].map(x => x.toString(16).padStart(2, '0')).join('').toLowerCase();
}

// Fast authenticated Sheet -> App read (1 API round-trip instead of 14 browser CSV/htmlview fetches)
app.get('/api/sheet/read', async (req, res) => {
  const sess = getSessionTokens(req);
  const oauth2 = getOAuthClient(req);
  if (!sess || !oauth2) {
    return res.status(401).json({ ok: false, error: 'Not signed in with Google' });
  }
  const sheetId = String(req.query.sheetId || '').trim();
  if (!sheetId) return res.status(400).json({ ok: false, error: 'Missing sheetId' });

  attachTokenRefresh(oauth2, sess, res);
  const sheets = google.sheets({ version: 'v4', auth: oauth2 });
  const tabNames = ['JAN', 'FEB', 'MAR', 'APR', 'MAY', 'JUN', 'JUL', 'AUG', 'SEP', 'OCT', 'NOV', 'DEC'];

  try {
    const allRanges = ['Dashboard!A1:AA31', ...tabNames.map(t => `${t}!A1:N52`)];
    const meta = await sheets.spreadsheets.get({
      spreadsheetId: sheetId,
      ranges: allRanges,
      includeGridData: true,
      fields: 'properties.title,sheets(properties.title,data.rowData.values(formattedValue,effectiveFormat(backgroundColor,textFormat.strikethrough)))',
    });

    const allSheets = meta.data.sheets || [];
    const dashSheet = allSheets.find(s => /^(dashboard|yearly)$/i.test(s.properties.title)) || allSheets[0];
    const rowData = (dashSheet && dashSheet.data && dashSheet.data[0] && dashSheet.data[0].rowData) || [];
    const cellAt = (r0, c0) => (rowData[r0] && rowData[r0].values && rowData[r0].values[c0]) || null;

    const a1Cell = cellAt(0, 0);
    const sheetTitle = (a1Cell && a1Cell.formattedValue ? a1Cell.formattedValue.trim() : '') || (meta.data.properties && meta.data.properties.title) || 'War Map 2027';

    const keys = [];
    for (let r = 4; r <= 14; r++) {
      const sw = cellAt(r, 25);
      const lb = cellAt(r, 26);
      const lbl = lb && lb.formattedValue ? lb.formattedValue.trim() : '';
      const hex = sw && sw.effectiveFormat ? rgbObjToHex(sw.effectiveFormat.backgroundColor) : null;
      if (lbl && hex) {
        keys.push({ kid: `sheet_key_${r - 4}`, name: lbl, hex });
      }
    }

    const ignoreBg = new Set(['#ffffff', '#d9d9d9', '#000000', '#f0f0f0']);
    const coloredDays = [];
    const qRows = [4, 11, 18, 25];
    qRows.forEach((startR, qIdx) => {
      for (let r = startR; r < startR + 6; r++) {
        for (let c = 3; c <= 23; c++) {
          const cell = cellAt(r, c);
          if (!cell || !cell.formattedValue) continue;
          const txt = cell.formattedValue.trim();
          const dNum = parseInt(txt, 10);
          if (isNaN(dNum) || dNum < 1 || dNum > 31 || String(dNum) !== txt) continue;
          const hex = cell.effectiveFormat ? rgbObjToHex(cell.effectiveFormat.backgroundColor) : null;
          if (!hex || ignoreBg.has(hex)) continue;
          const m = qIdx * 3 + Math.floor((c - 3) / 7);
          coloredDays.push({ m, day: dNum, hex });
        }
      }
    });

    const months = [];
    const monthsDone = [];
    for (const tName of tabNames) {
      const mSheet = allSheets.find(s => s.properties.title.toUpperCase() === tName);
      const mRowsData = (mSheet && mSheet.data && mSheet.data[0] && mSheet.data[0].rowData) || [];
      const valGrid = [];
      const doneGrid = [];
      for (let r = 0; r < mRowsData.length; r++) {
        const vals = (mRowsData[r] && mRowsData[r].values) || [];
        valGrid.push(vals.map(v => (v && v.formattedValue) || ''));
        doneGrid.push(vals.map(v => Boolean(v && v.effectiveFormat && v.effectiveFormat.textFormat && v.effectiveFormat.textFormat.strikethrough)));
      }
      months.push(valGrid);
      monthsDone.push(doneGrid);
    }
    res.json({ ok: true, sheetTitle, keys, coloredDays, months, monthsDone });
  } catch (err) {
    res.status(500).json({ ok: false, error: err.message });
  }
});

// 2-Way Sheet Write Endpoint (used automatically when signed in via Google OAuth)
app.post('/api/sheet/write', async (req, res) => {
  const sess = getSessionTokens(req);
  const oauth2 = getOAuthClient(req);
  if (!sess || !oauth2) {
    return res.status(401).json({ ok: false, error: 'Not signed in with Google' });
  }
  attachTokenRefresh(oauth2, sess, res);
  const sheets = google.sheets({ version: 'v4', auth: oauth2 });
  const { sheetId, action, month, monthShort, day, text, done, days, hex, name, oldName } = req.body || {};
  if (!sheetId) return res.status(400).json({ ok: false, error: 'Missing sheetId' });

  const tabNames = ['JAN', 'FEB', 'MAR', 'APR', 'MAY', 'JUN', 'JUL', 'AUG', 'SEP', 'OCT', 'NOV', 'DEC'];
  const tabName = tabNames[month] || monthShort;

  try {
    const result = await withSheetLock(sheetId, async () => {
    if (action === 'addTask' || action === 'toggleTask' || action === 'deleteTask') {
      const resp = await sheets.spreadsheets.values.get({
        spreadsheetId: sheetId,
        range: `${tabName}!A1:N52`,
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
      if (targetR === -1) return { status: 404, body: { ok: false, error: 'Day not found in sheet' } };

      const colLetter = String.fromCharCode(64 + targetC);
      if (action === 'addTask') {
        const cleanNew = String(text || '').trim();
        let alreadyExists = false;
        let firstEmptyR = -1;
        for (let offset = 1; offset <= 7; offset++) {
          const rIdx = targetR + offset;
          const curVal = ((rows[rIdx - 1] || [])[targetC - 1] || '').trim();
          if (curVal === cleanNew && cleanNew) { alreadyExists = true; break; }
          if (!curVal && firstEmptyR === -1) firstEmptyR = rIdx;
        }
        if (!alreadyExists && firstEmptyR === -1 && cleanNew) {
          return { status: 409, body: { ok: false, error: 'Day is full (max 7 tasks per day in sheet)' } };
        }
        if (!alreadyExists && firstEmptyR !== -1 && cleanNew) {
          await sheets.spreadsheets.values.update({
            spreadsheetId: sheetId,
            range: `${tabName}!${colLetter}${firstEmptyR}`,
            valueInputOption: 'RAW',
            requestBody: { values: [[cleanNew]] },
          });
        }
      } else if (action === 'deleteTask') {
        const cleanDel = String(text || '').trim();
        for (let offset = 1; offset <= 7; offset++) {
          const rIdx = targetR + offset;
          const curVal = ((rows[rIdx - 1] || [])[targetC - 1] || '').trim();
          if (curVal === cleanDel && cleanDel) {
            await sheets.spreadsheets.values.clear({
              spreadsheetId: sheetId,
              range: `${tabName}!${colLetter}${rIdx}`,
            });
            break;
          }
        }
      } else if (action === 'toggleTask') {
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
    } else if (action === 'addObjective' || action === 'toggleObjective') {
      const resp = await sheets.spreadsheets.values.get({
        spreadsheetId: sheetId,
        range: `${tabName}!E45:E55`,
      });
      const rows = resp.data.values || [];
      const cleanObj = String(text || '').trim();
      if (action === 'addObjective' && cleanObj) {
        const exists = rows.some(r => String((r || [])[0] || '').trim() === cleanObj);
        if (!exists) {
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
            valueInputOption: 'RAW',
            requestBody: { values: [[cleanObj]] },
          });
        }
      } else if (action === 'toggleObjective' && cleanObj) {
        const meta = await sheets.spreadsheets.get({ spreadsheetId: sheetId });
        const sh = (meta.data.sheets || []).find(s => s.properties.title === tabName);
        if (sh) {
          for (let i = 0; i < rows.length; i++) {
            if (String((rows[i] || [])[0] || '').trim() === cleanObj) {
              const rIdx = 45 + i;
              await sheets.spreadsheets.batchUpdate({
                spreadsheetId: sheetId,
                requestBody: {
                  requests: [{
                    repeatCell: {
                      range: {
                        sheetId: sh.properties.sheetId,
                        startRowIndex: rIdx - 1,
                        endRowIndex: rIdx,
                        startColumnIndex: 4,
                        endColumnIndex: 5,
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
    } else if (action === 'saveKey' || action === 'deleteKey') {
      const meta = await sheets.spreadsheets.get({ spreadsheetId: sheetId });
      const dash = (meta.data.sheets || []).find(s => /^(dashboard|yearly)$/i.test(s.properties.title));
      if (dash) {
        const dashTitle = dash.properties.title;
        const valsResp = await sheets.spreadsheets.values.get({
          spreadsheetId: sheetId,
          range: `${dashTitle}!AA5:AA14`,
        });
        const rows = valsResp.data.values || [];
        const matchLabel = String(oldName || name || '').trim();
        let targetRow1 = -1;
        let firstEmpty1 = -1;
        for (let i = 0; i < 10; i++) {
          const cur = String((rows[i] || [])[0] || '').trim();
          if (cur && matchLabel && cur.toLowerCase() === matchLabel.toLowerCase()) {
            targetRow1 = 5 + i;
            break;
          }
          if (!cur && firstEmpty1 === -1) firstEmpty1 = 5 + i;
        }
        if (action === 'deleteKey' && targetRow1 !== -1) {
          await sheets.spreadsheets.values.clear({
            spreadsheetId: sheetId,
            range: `${dashTitle}!AA${targetRow1}`,
          });
        } else if (action === 'saveKey' && name) {
          const r1 = targetRow1 !== -1 ? targetRow1 : firstEmpty1;
          if (r1 !== -1) {
            await sheets.spreadsheets.values.update({
              spreadsheetId: sheetId,
              range: `${dashTitle}!AA${r1}`,
              valueInputOption: 'RAW',
              requestBody: { values: [[String(name).trim()]] },
            });
            const cleanHex = String(hex || '#8b5cf6').replace('#', '');
            if (cleanHex.length === 6) {
              const color = {
                red: parseInt(cleanHex.slice(0, 2), 16) / 255,
                green: parseInt(cleanHex.slice(2, 4), 16) / 255,
                blue: parseInt(cleanHex.slice(4, 6), 16) / 255,
              };
              await sheets.spreadsheets.batchUpdate({
                spreadsheetId: sheetId,
                requestBody: {
                  requests: [{
                    repeatCell: {
                      range: {
                        sheetId: dash.properties.sheetId,
                        startRowIndex: r1 - 1,
                        endRowIndex: r1,
                        startColumnIndex: 25,
                        endColumnIndex: 26,
                      },
                      cell: { userEnteredFormat: { backgroundColor: color } },
                      fields: 'userEnteredFormat.backgroundColor',
                    },
                  }],
                },
              });
            }
          }
        }
      }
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
    return { status: 200, body: { ok: true } };
    });
    res.status(result.status).json(result.body);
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
