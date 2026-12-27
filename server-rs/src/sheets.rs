use axum::{
    extract::{Query, State},
    http::{header, HeaderMap, HeaderValue, StatusCode},
    response::{IntoResponse, Response},
    Json,
};
use serde::{Deserialize, Serialize};
use serde_json::{json, Value};

use crate::{
    auth::{build_session_cookie, ensure_fresh_access_token, get_session, seal_session},
    AppState,
};

const TAB_NAMES: [&str; 12] = [
    "JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC",
];

fn rgb_to_hex(c: &Value) -> Option<String> {
    let obj = c.as_object()?;
    let r = (obj.get("red").and_then(|v| v.as_f64()).unwrap_or(0.0) * 255.0).round() as u8;
    let g = (obj.get("green").and_then(|v| v.as_f64()).unwrap_or(0.0) * 255.0).round() as u8;
    let b = (obj.get("blue").and_then(|v| v.as_f64()).unwrap_or(0.0) * 255.0).round() as u8;
    Some(format!("#{r:02x}{g:02x}{b:02x}"))
}

fn hex_to_rgb(hex: &str) -> Value {
    let clean = hex.trim_start_matches('#');
    if clean.len() != 6 {
        return json!({ "red": 1.0, "green": 1.0, "blue": 1.0 });
    }
    let r = u8::from_str_radix(&clean[0..2], 16).unwrap_or(255) as f64 / 255.0;
    let g = u8::from_str_radix(&clean[2..4], 16).unwrap_or(255) as f64 / 255.0;
    let b = u8::from_str_radix(&clean[4..6], 16).unwrap_or(255) as f64 / 255.0;
    json!({ "red": r, "green": g, "blue": b })
}

#[derive(Deserialize)]
pub struct ReadQuery {
    #[serde(rename = "sheetId")]
    sheet_id: Option<String>,
}

#[derive(Serialize)]
struct KeyOut {
    kid: String,
    name: String,
    hex: String,
}

#[derive(Serialize)]
struct ColoredDayOut {
    m: usize,
    day: i64,
    hex: String,
}

fn err_resp(status: StatusCode, msg: &str) -> Response {
    (status, Json(json!({ "ok": false, "error": msg }))).into_response()
}

pub async fn read_sheet(
    State(state): State<AppState>,
    headers: HeaderMap,
    Query(q): Query<ReadQuery>,
) -> Response {
    let Some(mut sess) = get_session(&state, &headers) else {
        return err_resp(StatusCode::UNAUTHORIZED, "Not signed in with Google");
    };
    let sheet_id = q.sheet_id.unwrap_or_default().trim().to_string();
    if sheet_id.is_empty() {
        return err_resp(StatusCode::BAD_REQUEST, "Missing sheetId");
    }
    let (token, refreshed) = match ensure_fresh_access_token(&state, &mut sess).await {
        Ok(v) => v,
        Err(e) => return err_resp(StatusCode::UNAUTHORIZED, &e),
    };

    let mut query: Vec<(&str, String)> = Vec::with_capacity(15);
    query.push(("ranges", "Dashboard!A1:AA31".to_string()));
    for t in TAB_NAMES {
        query.push(("ranges", format!("{t}!A1:N52")));
    }
    query.push(("includeGridData", "true".to_string()));
    query.push((
        "fields",
        "properties.title,sheets(properties.title,data.rowData.values(formattedValue,effectiveFormat(backgroundColor,textFormat.strikethrough)))".to_string(),
    ));

    let url = format!("https://sheets.googleapis.com/v4/spreadsheets/{sheet_id}");
    let resp = match state.http.get(&url).bearer_auth(&token).query(&query).send().await {
        Ok(r) => r,
        Err(e) => return err_resp(StatusCode::INTERNAL_SERVER_ERROR, &e.to_string()),
    };

    if !resp.status().is_success() {
        let txt = resp.text().await.unwrap_or_else(|_| "Google Sheets API error".into());
        return err_resp(StatusCode::INTERNAL_SERVER_ERROR, &txt);
    }

    let meta: Value = match resp.json().await {
        Ok(v) => v,
        Err(e) => return err_resp(StatusCode::INTERNAL_SERVER_ERROR, &e.to_string()),
    };

    let all_sheets = meta.get("sheets").and_then(|v| v.as_array()).cloned().unwrap_or_default();
    let dash_sheet = all_sheets
        .iter()
        .find(|s| {
            let t = s.pointer("/properties/title").and_then(|x| x.as_str()).unwrap_or("");
            t.eq_ignore_ascii_case("dashboard") || t.eq_ignore_ascii_case("yearly")
        })
        .or_else(|| all_sheets.first());

    let row_data = dash_sheet
        .and_then(|s| s.pointer("/data/0/rowData"))
        .and_then(|v| v.as_array())
        .cloned()
        .unwrap_or_default();

    let cell_at = |r0: usize, c0: usize| -> Option<&Value> {
        row_data
            .get(r0)
            .and_then(|r| r.get("values"))
            .and_then(|v| v.as_array())
            .and_then(|arr| arr.get(c0))
    };

    let a1_val = cell_at(0, 0)
        .and_then(|c| c.get("formattedValue"))
        .and_then(|v| v.as_str())
        .map(str::trim)
        .filter(|s| !s.is_empty());
    let doc_title = meta
        .pointer("/properties/title")
        .and_then(|v| v.as_str())
        .map(str::trim)
        .filter(|s| !s.is_empty());
    let sheet_title = a1_val.or(doc_title).unwrap_or("War Map 2027").to_string();

    let mut keys = Vec::new();
    for r in 4..=14 {
        let lbl = cell_at(r, 26)
            .and_then(|c| c.get("formattedValue"))
            .and_then(|v| v.as_str())
            .map(str::trim)
            .unwrap_or("");
        let hex = cell_at(r, 25)
            .and_then(|c| c.pointer("/effectiveFormat/backgroundColor"))
            .and_then(rgb_to_hex);
        if !lbl.is_empty() {
            if let Some(h) = hex {
                keys.push(KeyOut {
                    kid: format!("sheet_key_{}", r - 4),
                    name: lbl.to_string(),
                    hex: h,
                });
            }
        }
    }

    let ignore = ["#ffffff", "#d9d9d9", "#000000", "#f0f0f0"];
    let mut colored_days = Vec::new();
    let mut quarter_goals: Vec<Vec<String>> = vec![Vec::new(); 4];
    for (q_idx, start_r) in [4usize, 11, 18, 25].into_iter().enumerate() {
        for r in start_r..(start_r + 6) {
            let g_txt = cell_at(r, 0)
                .and_then(|c| c.get("formattedValue"))
                .and_then(|v| v.as_str())
                .map(str::trim)
                .unwrap_or("")
                .to_string();
            quarter_goals[q_idx].push(g_txt);
            for c in 3..=23 {
                let Some(cell) = cell_at(r, c) else { continue };
                let Some(txt) = cell.get("formattedValue").and_then(|v| v.as_str()).map(str::trim) else {
                    continue;
                };
                let Ok(d_num) = txt.parse::<i64>() else { continue };
                if !(1..=31).contains(&d_num) || d_num.to_string() != txt {
                    continue;
                }
                let Some(hex) = cell.pointer("/effectiveFormat/backgroundColor").and_then(rgb_to_hex) else {
                    continue;
                };
                if ignore.contains(&hex.as_str()) {
                    continue;
                }
                colored_days.push(ColoredDayOut {
                    m: q_idx * 3 + (c - 3) / 7,
                    day: d_num,
                    hex,
                });
            }
        }
    }

    let mut months = Vec::with_capacity(12);
    let mut months_done = Vec::with_capacity(12);
    for t_name in TAB_NAMES {
        let m_sheet = all_sheets.iter().find(|s| {
            s.pointer("/properties/title")
                .and_then(|x| x.as_str())
                .is_some_and(|t| t.eq_ignore_ascii_case(t_name))
        });
        let m_rows = m_sheet
            .and_then(|s| s.pointer("/data/0/rowData"))
            .and_then(|v| v.as_array())
            .cloned()
            .unwrap_or_default();
        let mut val_grid = Vec::with_capacity(m_rows.len());
        let mut done_grid = Vec::with_capacity(m_rows.len());
        for row in m_rows {
            let vals = row.get("values").and_then(|v| v.as_array()).cloned().unwrap_or_default();
            let mut v_row = Vec::with_capacity(vals.len());
            let mut d_row = Vec::with_capacity(vals.len());
            for cell in vals {
                let s = cell
                    .get("formattedValue")
                    .and_then(|v| v.as_str())
                    .unwrap_or("")
                    .to_string();
                let done = cell
                    .pointer("/effectiveFormat/textFormat/strikethrough")
                    .and_then(|v| v.as_bool())
                    .unwrap_or(false);
                v_row.push(s);
                d_row.push(done);
            }
            val_grid.push(v_row);
            done_grid.push(d_row);
        }
        months.push(val_grid);
        months_done.push(done_grid);
    }

    let mut out = Json(json!({
        "ok": true,
        "sheetTitle": sheet_title,
        "keys": keys,
        "coloredDays": colored_days,
        "quarterGoals": quarter_goals,
        "months": months,
        "monthsDone": months_done
    }))
    .into_response();

    if refreshed {
        if let Some(sealed) = seal_session(&state.cookie_key, &sess) {
            if let Ok(hv) = HeaderValue::from_str(&build_session_cookie(&sealed, state.is_prod)) {
                out.headers_mut().append(header::SET_COOKIE, hv);
            }
        }
    }
    out
}

#[derive(Deserialize)]
pub struct DayCoord {
    m: usize,
    day: i64,
}

#[derive(Deserialize)]
pub struct WriteBody {
    #[serde(rename = "sheetId")]
    sheet_id: Option<String>,
    action: Option<String>,
    month: Option<usize>,
    #[serde(rename = "monthShort")]
    month_short: Option<String>,
    day: Option<i64>,
    text: Option<String>,
    done: Option<bool>,
    days: Option<Vec<DayCoord>>,
    hex: Option<String>,
    name: Option<String>,
    #[serde(rename = "oldName")]
    old_name: Option<String>,
    quarter: Option<usize>,
    row: Option<usize>,
}

async fn get_values(http: &reqwest::Client, token: &str, sheet_id: &str, range: &str) -> Result<Vec<Vec<String>>, String> {
    let url = format!(
        "https://sheets.googleapis.com/v4/spreadsheets/{sheet_id}/values/{}",
        urlencoding::encode(range)
    );
    let r = http.get(&url).bearer_auth(token).send().await.map_err(|e| e.to_string())?;
    if !r.status().is_success() {
        return Err(r.text().await.unwrap_or_else(|_| "Sheets values.get failed".into()));
    }
    let v: Value = r.json().await.map_err(|e| e.to_string())?;
    let rows = v.get("values").and_then(|x| x.as_array()).cloned().unwrap_or_default();
    Ok(rows
        .into_iter()
        .map(|row| {
            row.as_array()
                .cloned()
                .unwrap_or_default()
                .into_iter()
                .map(|c| c.as_str().unwrap_or("").to_string())
                .collect()
        })
        .collect())
}

async fn update_cell(http: &reqwest::Client, token: &str, sheet_id: &str, range: &str, val: &str) -> Result<(), String> {
    let url = format!(
        "https://sheets.googleapis.com/v4/spreadsheets/{sheet_id}/values/{}?valueInputOption=RAW",
        urlencoding::encode(range)
    );
    let r = http
        .put(&url)
        .bearer_auth(token)
        .json(&json!({ "values": [[val]] }))
        .send()
        .await
        .map_err(|e| e.to_string())?;
    if !r.status().is_success() {
        return Err(r.text().await.unwrap_or_else(|_| "Sheets values.update failed".into()));
    }
    Ok(())
}

async fn clear_cell(http: &reqwest::Client, token: &str, sheet_id: &str, range: &str) -> Result<(), String> {
    let url = format!(
        "https://sheets.googleapis.com/v4/spreadsheets/{sheet_id}/values/{}:clear",
        urlencoding::encode(range)
    );
    let r = http.post(&url).bearer_auth(token).json(&json!({})).send().await.map_err(|e| e.to_string())?;
    if !r.status().is_success() {
        return Err(r.text().await.unwrap_or_else(|_| "Sheets values.clear failed".into()));
    }
    Ok(())
}

async fn get_sheet_id_by_name(http: &reqwest::Client, token: &str, spreadsheet_id: &str, match_dash: bool, tab: &str) -> Result<Option<(i64, String)>, String> {
    let url = format!("https://sheets.googleapis.com/v4/spreadsheets/{spreadsheet_id}?fields=sheets(properties(sheetId,title))");
    let r = http.get(&url).bearer_auth(token).send().await.map_err(|e| e.to_string())?;
    if !r.status().is_success() {
        return Err(r.text().await.unwrap_or_else(|_| "Sheets metadata failed".into()));
    }
    let v: Value = r.json().await.map_err(|e| e.to_string())?;
    let sheets = v.get("sheets").and_then(|x| x.as_array()).cloned().unwrap_or_default();
    for s in sheets {
        let title = s.pointer("/properties/title").and_then(|x| x.as_str()).unwrap_or("");
        let id = s.pointer("/properties/sheetId").and_then(|x| x.as_i64()).unwrap_or(0);
        let matched = if match_dash {
            title.eq_ignore_ascii_case("dashboard") || title.eq_ignore_ascii_case("yearly")
        } else {
            title == tab
        };
        if matched {
            return Ok(Some((id, title.to_string())));
        }
    }
    Ok(None)
}

async fn batch_update(http: &reqwest::Client, token: &str, sheet_id: &str, requests: Vec<Value>) -> Result<(), String> {
    if requests.is_empty() {
        return Ok(());
    }
    let url = format!("https://sheets.googleapis.com/v4/spreadsheets/{sheet_id}:batchUpdate");
    let r = http
        .post(&url)
        .bearer_auth(token)
        .json(&json!({ "requests": requests }))
        .send()
        .await
        .map_err(|e| e.to_string())?;
    if !r.status().is_success() {
        return Err(r.text().await.unwrap_or_else(|_| "Sheets batchUpdate failed".into()));
    }
    Ok(())
}

pub async fn write_sheet(
    State(state): State<AppState>,
    headers: HeaderMap,
    Json(body): Json<WriteBody>,
) -> Response {
    let Some(mut sess) = get_session(&state, &headers) else {
        return err_resp(StatusCode::UNAUTHORIZED, "Not signed in with Google");
    };
    let sheet_id = body.sheet_id.unwrap_or_default().trim().to_string();
    if sheet_id.is_empty() {
        return err_resp(StatusCode::BAD_REQUEST, "Missing sheetId");
    }
    let (token, _) = match ensure_fresh_access_token(&state, &mut sess).await {
        Ok(v) => v,
        Err(e) => return err_resp(StatusCode::UNAUTHORIZED, &e),
    };

    let lock = state.get_sheet_lock(&sheet_id).await;
    let _guard = lock.lock().await;

    let action = body.action.as_deref().unwrap_or("");
    let tab_name = body
        .month
        .and_then(|m| TAB_NAMES.get(m).copied())
        .map(String::from)
        .or_else(|| body.month_short.clone())
        .unwrap_or_default();

    let res: Result<(StatusCode, Value), String> = async {
        match action {
            "addTask" | "toggleTask" | "deleteTask" => {
                let rows = get_values(&state.http, &token, &sheet_id, &format!("{tab_name}!A1:N52")).await?;
                let day = body.day.unwrap_or(0);
                let mut found = None;
                for r in [4usize, 12, 20, 28, 36, 44] {
                    let row = rows.get(r - 1);
                    for c in [1usize, 3, 5, 7, 9, 11, 13] {
                        if r == 44 && c > 3 {
                            continue;
                        }
                        let cell_num = row
                            .and_then(|rw| rw.get(c - 1))
                            .and_then(|s| s.trim().parse::<i64>().ok());
                        if cell_num == Some(day) {
                            found = Some((r, c));
                            break;
                        }
                    }
                    if found.is_some() {
                        break;
                    }
                }
                let Some((target_r, target_c)) = found else {
                    return Ok((StatusCode::NOT_FOUND, json!({ "ok": false, "error": "Day not found in sheet" })));
                };
                let col_letter = char::from(b'A' + (target_c as u8) - 1);
                let clean = body.text.as_deref().unwrap_or("").trim();

                if action == "addTask" {
                    let mut exists = false;
                    let mut first_empty = None;
                    for off in 1..=7 {
                        let r_idx = target_r + off;
                        let cur = rows.get(r_idx - 1).and_then(|rw| rw.get(target_c - 1)).map(|s| s.trim()).unwrap_or("");
                        if !clean.is_empty() && cur == clean {
                            exists = true;
                            break;
                        }
                        if cur.is_empty() && first_empty.is_none() {
                            first_empty = Some(r_idx);
                        }
                    }
                    if !exists && first_empty.is_none() && !clean.is_empty() {
                        return Ok((StatusCode::CONFLICT, json!({ "ok": false, "error": "Day is full (max 7 tasks per day in sheet)" })));
                    }
                    if !exists && !clean.is_empty() {
                        if let Some(r_idx) = first_empty {
                            update_cell(&state.http, &token, &sheet_id, &format!("{tab_name}!{col_letter}{r_idx}"), clean).await?;
                        }
                    }
                } else if action == "deleteTask" {
                    for off in 1..=7 {
                        let r_idx = target_r + off;
                        let cur = rows.get(r_idx - 1).and_then(|rw| rw.get(target_c - 1)).map(|s| s.trim()).unwrap_or("");
                        if !clean.is_empty() && cur == clean {
                            clear_cell(&state.http, &token, &sheet_id, &format!("{tab_name}!{col_letter}{r_idx}")).await?;
                            break;
                        }
                    }
                } else if let Some((sid, _)) = get_sheet_id_by_name(&state.http, &token, &sheet_id, false, &tab_name).await? {
                    for off in 1..=7 {
                        let r_idx = target_r + off;
                        let cur = rows.get(r_idx - 1).and_then(|rw| rw.get(target_c - 1)).map(|s| s.trim()).unwrap_or("");
                        if cur == clean {
                            let req = json!({
                                "repeatCell": {
                                    "range": { "sheetId": sid, "startRowIndex": r_idx - 1, "endRowIndex": r_idx, "startColumnIndex": target_c - 1, "endColumnIndex": target_c },
                                    "cell": { "userEnteredFormat": { "textFormat": { "strikethrough": body.done.unwrap_or(false) } } },
                                    "fields": "userEnteredFormat.textFormat.strikethrough"
                                }
                            });
                            batch_update(&state.http, &token, &sheet_id, vec![req]).await?;
                            break;
                        }
                    }
                }
            }
            "addObjective" | "toggleObjective" => {
                let rows = get_values(&state.http, &token, &sheet_id, &format!("{tab_name}!E45:E55")).await?;
                let clean = body.text.as_deref().unwrap_or("").trim();
                if action == "addObjective" && !clean.is_empty() {
                    let exists = rows.iter().any(|r| r.first().map(|s| s.trim()).unwrap_or("") == clean);
                    if !exists {
                        let next_r = rows
                            .iter()
                            .position(|r| r.first().map(|s| s.trim()).unwrap_or("").is_empty())
                            .map(|i| 45 + i)
                            .unwrap_or(45 + rows.len());
                        update_cell(&state.http, &token, &sheet_id, &format!("{tab_name}!E{next_r}"), clean).await?;
                    }
                } else if action == "toggleObjective" && !clean.is_empty() {
                    if let Some((sid, _)) = get_sheet_id_by_name(&state.http, &token, &sheet_id, false, &tab_name).await? {
                        for (i, row) in rows.iter().enumerate() {
                            if row.first().map(|s| s.trim()).unwrap_or("") == clean {
                                let r_idx = 45 + i;
                                let req = json!({
                                    "repeatCell": {
                                        "range": { "sheetId": sid, "startRowIndex": r_idx - 1, "endRowIndex": r_idx, "startColumnIndex": 4, "endColumnIndex": 5 },
                                        "cell": { "userEnteredFormat": { "textFormat": { "strikethrough": body.done.unwrap_or(false) } } },
                                        "fields": "userEnteredFormat.textFormat.strikethrough"
                                    }
                                });
                                batch_update(&state.http, &token, &sheet_id, vec![req]).await?;
                                break;
                            }
                        }
                    }
                }
            }
            "saveKey" | "deleteKey" => {
                if let Some((dash_id, dash_title)) = get_sheet_id_by_name(&state.http, &token, &sheet_id, true, "").await? {
                    let rows = get_values(&state.http, &token, &sheet_id, &format!("{dash_title}!AA5:AA14")).await?;
                    let match_lbl = body.old_name.as_deref().or(body.name.as_deref()).unwrap_or("").trim();
                    let mut target_r1 = None;
                    let mut first_empty = None;
                    for i in 0..10 {
                        let cur = rows.get(i).and_then(|r| r.first()).map(|s| s.trim()).unwrap_or("");
                        if !cur.is_empty() && !match_lbl.is_empty() && cur.eq_ignore_ascii_case(match_lbl) {
                            target_r1 = Some(5 + i);
                            break;
                        }
                        if cur.is_empty() && first_empty.is_none() {
                            first_empty = Some(5 + i);
                        }
                    }
                    if action == "deleteKey" {
                        if let Some(r1) = target_r1 {
                            clear_cell(&state.http, &token, &sheet_id, &format!("{dash_title}!AA{r1}")).await?;
                        }
                    } else if let Some(name) = body.name.as_deref().map(str::trim).filter(|s| !s.is_empty()) {
                        if let Some(r1) = target_r1.or(first_empty) {
                            update_cell(&state.http, &token, &sheet_id, &format!("{dash_title}!AA{r1}"), name).await?;
                            let rgb = hex_to_rgb(body.hex.as_deref().unwrap_or("#8b5cf6"));
                            let req = json!({
                                "repeatCell": {
                                    "range": { "sheetId": dash_id, "startRowIndex": r1 - 1, "endRowIndex": r1, "startColumnIndex": 25, "endColumnIndex": 26 },
                                    "cell": { "userEnteredFormat": { "backgroundColor": rgb } },
                                    "fields": "userEnteredFormat.backgroundColor"
                                }
                            });
                            batch_update(&state.http, &token, &sheet_id, vec![req]).await?;
                        }
                    }
                }
            }
            "colorDays" => {
                if let Some(days) = body.days {
                    if let Some((dash_id, dash_title)) = get_sheet_id_by_name(&state.http, &token, &sheet_id, true, "").await? {
                        let grid = get_values(&state.http, &token, &sheet_id, &format!("{dash_title}!D5:X31")).await?;
                        let hex = match body.hex.as_deref() {
                            None | Some("") | Some("transparent") => "#ffffff",
                            Some(h) => h,
                        };
                        let rgb = hex_to_rgb(hex);
                        let q_rows = [5usize, 12, 19, 26];
                        let mut requests = Vec::new();
                        for item in days {
                            let q = item.m / 3;
                            let m_in_q = item.m % 3;
                            let Some(&start_r) = q_rows.get(q) else { continue };
                            let start_c = 4 + m_in_q * 7;
                            for rr in 0..6 {
                                let row = grid.get(start_r - 5 + rr);
                                for cc in 0..7 {
                                    let num = row.and_then(|r| r.get(start_c - 4 + cc)).and_then(|s| s.trim().parse::<i64>().ok());
                                    if num == Some(item.day) {
                                        requests.push(json!({
                                            "repeatCell": {
                                                "range": {
                                                    "sheetId": dash_id,
                                                    "startRowIndex": start_r - 1 + rr,
                                                    "endRowIndex": start_r + rr,
                                                    "startColumnIndex": start_c - 1 + cc,
                                                    "endColumnIndex": start_c + cc
                                                },
                                                "cell": { "userEnteredFormat": { "backgroundColor": rgb } },
                                                "fields": "userEnteredFormat.backgroundColor"
                                            }
                                        }));
                                    }
                                }
                            }
                        }
                        batch_update(&state.http, &token, &sheet_id, requests).await?;
                    }
                }
            }
            "saveQuarterGoal" => {
                if let (Some(q), Some(row_off)) = (body.quarter, body.row) {
                    if q < 4 && row_off < 6 {
                        if let Some((_, dash_title)) = get_sheet_id_by_name(&state.http, &token, &sheet_id, true, "").await? {
                            let q_rows = [5usize, 12, 19, 26];
                            let r1 = q_rows[q] + row_off;
                            let val = body.text.as_deref().unwrap_or("").trim();
                            if val.is_empty() {
                                clear_cell(&state.http, &token, &sheet_id, &format!("{dash_title}!A{r1}")).await?;
                            } else {
                                update_cell(&state.http, &token, &sheet_id, &format!("{dash_title}!A{r1}"), val).await?;
                            }
                        }
                    }
                }
            }
            _ => {}
        }
        Ok((StatusCode::OK, json!({ "ok": true })))
    }
    .await;

    match res {
        Ok((st, val)) => (st, Json(val)).into_response(),
        Err(e) => err_resp(StatusCode::INTERNAL_SERVER_ERROR, &e),
    }
}
