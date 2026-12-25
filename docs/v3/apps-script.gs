// Paste this into your Google Sheet: Extensions -> Apps Script -> Deploy -> New deployment -> Web app (Execute as: Me, Who has access: Anyone)
function doPost(e) {
  try {
    var payload = JSON.parse(e.postData.contents || '{}');
    var ss = SpreadsheetApp.getActiveSpreadsheet();
    var action = payload.action;

    if (action === 'addTask' || action === 'toggleTask') {
      var tabNames = ['JAN','FEB','MAR','APR','MAY','JUN','JUL','AUG','SEP','OCT','NOV','DEC'];
      var sheet = ss.getSheetByName(tabNames[payload.month]) || ss.getSheetByName(payload.monthShort);
      if (!sheet) return ContentService.createTextOutput('sheet_not_found');

      var dayRows = [4, 12, 20, 28, 36, 44];
      var dayCols = [1, 3, 5, 7, 9, 11, 13];
      var targetR = -1, targetC = -1;
      for (var i = 0; i < dayRows.length; i++) {
        var r = dayRows[i];
        var vals = sheet.getRange(r, 1, 1, 14).getValues()[0];
        for (var j = 0; j < dayCols.length; j++) {
          var c = dayCols[j];
          if (r === 44 && c > 3) continue;
          if (Number(vals[c - 1]) === Number(payload.day)) {
            targetR = r;
            targetC = c;
            break;
          }
        }
        if (targetR !== -1) break;
      }
      if (targetR === -1) return ContentService.createTextOutput('day_not_found');

      if (action === 'addTask' && targetR < 44) {
        for (var offset = 1; offset <= 7; offset++) {
          var cell = sheet.getRange(targetR + offset, targetC);
          if (String(cell.getValue()).trim() === '') {
            cell.setValue(payload.text || '');
            break;
          }
        }
      } else if (action === 'toggleTask' && targetR < 44) {
        for (var offset2 = 1; offset2 <= 7; offset2++) {
          var c2 = sheet.getRange(targetR + offset2, targetC);
          if (String(c2.getValue()).trim() === String(payload.text || '').trim()) {
            c2.setFontLine(payload.done ? 'line-through' : 'none');
            break;
          }
        }
      }
    } else if (action === 'addObjective') {
      var tabNames2 = ['JAN','FEB','MAR','APR','MAY','JUN','JUL','AUG','SEP','OCT','NOV','DEC'];
      var sh2 = ss.getSheetByName(tabNames2[payload.month]);
      if (sh2) {
        for (var rObj = 45; rObj <= 55; rObj++) {
          var oc = sh2.getRange(rObj, 5); // Column E
          if (String(oc.getValue()).trim() === '') {
            oc.setValue(payload.text || '');
            break;
          }
        }
      }
    } else if (action === 'colorDays') {
      var dash = ss.getSheetByName('Dashboard');
      if (dash && Array.isArray(payload.days)) {
        var qRows = [5, 12, 19, 26];
        var bgHex = (!payload.hex || payload.hex === 'transparent') ? '#ffffff' : payload.hex;
        payload.days.forEach(function (item) {
          var q = Math.floor(item.m / 3);
          var mInQ = item.m % 3;
          var startR = qRows[q];
          var startC = 4 + mInQ * 7; // D=4, K=11, R=18
          var block = dash.getRange(startR, startC, 6, 7).getValues();
          for (var rr = 0; rr < 6; rr++) {
            for (var cc = 0; cc < 7; cc++) {
              if (Number(block[rr][cc]) === Number(item.day)) {
                dash.getRange(startR + rr, startC + cc).setBackground(bgHex);
              }
            }
          }
        });
      }
    }
    return ContentService.createTextOutput('ok');
  } catch (err) {
    return ContentService.createTextOutput('err:' + err.message);
  }
}
