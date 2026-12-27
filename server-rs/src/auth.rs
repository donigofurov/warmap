use aes_gcm::{
    aead::{Aead, KeyInit},
    Aes256Gcm, Nonce,
};
use axum::{
    extract::{Query, State},
    http::{header, HeaderMap, HeaderValue, StatusCode},
    response::{Html, IntoResponse, Redirect, Response},
    Json,
};
use base64::{engine::general_purpose::URL_SAFE_NO_PAD, Engine};
use rand::RngCore;
use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};

use crate::AppState;

#[derive(Clone, Debug, Serialize, Deserialize)]
pub struct OAuthTokens {
    pub access_token: Option<String>,
    pub refresh_token: Option<String>,
    pub expiry_date: Option<i64>,
}

#[derive(Clone, Debug, Serialize, Deserialize)]
pub struct SessionData {
    pub tokens: OAuthTokens,
    pub email: String,
}

pub fn derive_key(secret: &str) -> [u8; 32] {
    let mut hasher = Sha256::new();
    hasher.update(secret.as_bytes());
    hasher.finalize().into()
}

pub fn seal_session(key: &[u8; 32], sess: &SessionData) -> Option<String> {
    let json = serde_json::to_vec(sess).ok()?;
    let cipher = Aes256Gcm::new_from_slice(key).ok()?;
    let mut iv = [0u8; 12];
    rand::thread_rng().fill_bytes(&mut iv);
    let ct = cipher.encrypt(Nonce::from_slice(&iv), json.as_slice()).ok()?;
    let mut out = Vec::with_capacity(12 + ct.len());
    out.extend_from_slice(&iv);
    out.extend_from_slice(&ct);
    Some(URL_SAFE_NO_PAD.encode(out))
}

pub fn unseal_session(key: &[u8; 32], token: &str) -> Option<SessionData> {
    let raw = URL_SAFE_NO_PAD.decode(token.trim()).ok()?;
    if raw.len() < 28 {
        return None;
    }
    let cipher = Aes256Gcm::new_from_slice(key).ok()?;
    let pt = cipher.decrypt(Nonce::from_slice(&raw[..12]), &raw[12..]).ok()?;
    serde_json::from_slice(&pt).ok()
}

pub fn get_session(state: &AppState, headers: &HeaderMap) -> Option<SessionData> {
    if let Some(auth) = headers.get(header::AUTHORIZATION).and_then(|v| v.to_str().ok()) {
        if let Some(bearer) = auth.strip_prefix("Bearer ") {
            if let Some(s) = unseal_session(&state.cookie_key, bearer) {
                return Some(s);
            }
        }
    }
    let cookie_hdr = headers.get(header::COOKIE).and_then(|v| v.to_str().ok())?;
    for part in cookie_hdr.split(';') {
        let trimmed = part.trim();
        if let Some(val) = trimmed.strip_prefix("warmap_sess=") {
            if let Some(s) = unseal_session(&state.cookie_key, val) {
                return Some(s);
            }
        }
    }
    None
}

pub fn redirect_uri(state: &AppState, headers: &HeaderMap) -> String {
    if let Some(ref uri) = state.google_redirect_uri {
        if !uri.is_empty() {
            return uri.clone();
        }
    }
    let proto = headers
        .get("x-forwarded-proto")
        .and_then(|v| v.to_str().ok())
        .unwrap_or("https");
    let host = headers
        .get("x-forwarded-host")
        .or_else(|| headers.get(header::HOST))
        .and_then(|v| v.to_str().ok())
        .unwrap_or("localhost:3000");
    format!("{proto}://{host}/api/auth/google/callback")
}

pub fn build_session_cookie(sealed: &str, is_prod: bool) -> String {
    let sec = if is_prod { "; Secure" } else { "" };
    format!("warmap_sess={sealed}; Path=/; HttpOnly; SameSite=Lax; Max-Age=2592000{sec}")
}

pub async fn ensure_fresh_access_token(
    state: &AppState,
    sess: &mut SessionData,
) -> Result<(String, bool), String> {
    let now_ms = time::OffsetDateTime::now_utc().unix_timestamp() * 1000;
    let valid = sess
        .tokens
        .access_token
        .as_ref()
        .is_some_and(|t| !t.is_empty())
        && sess.tokens.expiry_date.is_some_and(|exp| exp > now_ms + 60_000);

    if valid {
        return Ok((sess.tokens.access_token.clone().unwrap_or_default(), false));
    }

    let refresh = sess
        .tokens
        .refresh_token
        .clone()
        .filter(|t| !t.is_empty())
        .ok_or_else(|| "Google session expired — sign in again".to_string())?;

    let (cid, csec) = state
        .oauth_creds()
        .ok_or_else(|| "Google OAuth not configured".to_string())?;

    #[derive(Deserialize)]
    struct RefreshResp {
        access_token: String,
        expires_in: Option<i64>,
    }

    let resp = state
        .http
        .post("https://oauth2.googleapis.com/token")
        .form(&[
            ("client_id", cid.as_str()),
            ("client_secret", csec.as_str()),
            ("refresh_token", refresh.as_str()),
            ("grant_type", "refresh_token"),
        ])
        .send()
        .await
        .map_err(|e| e.to_string())?;

    if !resp.status().is_success() {
        return Err("Failed to refresh Google OAuth token".to_string());
    }

    let parsed: RefreshResp = resp.json().await.map_err(|e| e.to_string())?;
    sess.tokens.access_token = Some(parsed.access_token.clone());
    sess.tokens.expiry_date = Some(now_ms + parsed.expires_in.unwrap_or(3600) * 1000);
    Ok((parsed.access_token, true))
}

#[derive(Deserialize)]
pub struct GoogleAuthQuery {
    mobile: Option<String>,
    desktop: Option<String>,
}

pub async fn google_login(
    State(state): State<AppState>,
    headers: HeaderMap,
    Query(q): Query<GoogleAuthQuery>,
) -> Response {
    let Some((cid, _)) = state.oauth_creds() else {
        return (
            StatusCode::NOT_IMPLEMENTED,
            "Google OAuth not configured. Set GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET in Railway Variables.",
        )
            .into_response();
    };
    let ruri = redirect_uri(&state, &headers);
    let auth_state = if q.mobile.as_deref() == Some("1") {
        "mobile"
    } else if q.desktop.as_deref() == Some("1") {
        "desktop"
    } else {
        "web"
    };
    let scope = "https://www.googleapis.com/auth/spreadsheets https://www.googleapis.com/auth/drive.file https://www.googleapis.com/auth/userinfo.email";
    let url = format!(
        "https://accounts.google.com/o/oauth2/v2/auth?client_id={}&redirect_uri={}&response_type=code&access_type=offline&prompt=consent&state={}&scope={}",
        urlencoding::encode(&cid),
        urlencoding::encode(&ruri),
        auth_state,
        urlencoding::encode(scope)
    );
    Redirect::temporary(&url).into_response()
}

#[derive(Deserialize)]
pub struct CallbackQuery {
    code: Option<String>,
    state: Option<String>,
}

pub async fn google_callback(
    State(state): State<AppState>,
    headers: HeaderMap,
    Query(q): Query<CallbackQuery>,
) -> Response {
    let Some((cid, csec)) = state.oauth_creds() else {
        return Redirect::temporary("/?auth=error").into_response();
    };
    let Some(code) = q.code else {
        return Redirect::temporary("/?auth=error").into_response();
    };
    let ruri = redirect_uri(&state, &headers);

    #[derive(Deserialize)]
    struct TokenResp {
        access_token: Option<String>,
        refresh_token: Option<String>,
        expires_in: Option<i64>,
    }

    let token_res = state
        .http
        .post("https://oauth2.googleapis.com/token")
        .form(&[
            ("code", code.as_str()),
            ("client_id", cid.as_str()),
            ("client_secret", csec.as_str()),
            ("redirect_uri", ruri.as_str()),
            ("grant_type", "authorization_code"),
        ])
        .send()
        .await;

    let Ok(resp) = token_res else {
        return Redirect::temporary("/?auth=error").into_response();
    };
    if !resp.status().is_success() {
        return Redirect::temporary("/?auth=error").into_response();
    }
    let Ok(tok) = resp.json::<TokenResp>().await else {
        return Redirect::temporary("/?auth=error").into_response();
    };

    let now_ms = time::OffsetDateTime::now_utc().unix_timestamp() * 1000;
    let access = tok.access_token.clone().unwrap_or_default();
    let mut email = String::new();
    if !access.is_empty() {
        if let Ok(u) = state
            .http
            .get("https://www.googleapis.com/oauth2/v2/userinfo")
            .bearer_auth(&access)
            .send()
            .await
        {
            if let Ok(v) = u.json::<serde_json::Value>().await {
                email = v.get("email").and_then(|x| x.as_str()).unwrap_or("").to_string();
            }
        }
    }

    let sess = SessionData {
        tokens: OAuthTokens {
            access_token: tok.access_token,
            refresh_token: tok.refresh_token,
            expiry_date: tok.expires_in.map(|e| now_ms + e * 1000),
        },
        email: email.clone(),
    };

    let Some(sealed) = seal_session(&state.cookie_key, &sess) else {
        return Redirect::temporary("/?auth=error").into_response();
    };

    if q.state.as_deref() == Some("mobile") {
        let deep_link = format!(
            "warmap://auth?token={}&email={}",
            urlencoding::encode(&sealed),
            urlencoding::encode(&email)
        );
        let deep_json = serde_json::to_string(&deep_link).unwrap_or_else(|_| "\"warmap://auth\"".into());
        let html = format!(
            "<!doctype html><html><head><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><title>War Map Sign-In</title><style>body{{background:#120f0b;color:#f5ede0;font-family:-apple-system,sans-serif;display:flex;flex-direction:column;align-items:center;justify-content:center;min-height:100vh;margin:0;padding:24px;text-align:center}}a{{display:inline-block;margin-top:16px;padding:14px 24px;border-radius:12px;background:#e06438;color:#fff;font-weight:700;text-decoration:none}}</style></head><body><h2>Signed in to War Map</h2><p>Returning to the app…</p><a href=\"{deep_link}\">Open War Map App →</a><script>window.location.href={deep_json};</script></body></html>"
        );
        return Html(html).into_response();
    }

    let dest = if q.state.as_deref() == Some("desktop") { "/desktop?auth=ok" } else { "/?auth=ok" };
    let mut r = Redirect::temporary(dest).into_response();
    if let Ok(hv) = HeaderValue::from_str(&build_session_cookie(&sealed, state.is_prod)) {
        r.headers_mut().append(header::SET_COOKIE, hv);
    }
    r
}

pub async fn auth_me(State(state): State<AppState>, headers: HeaderMap) -> impl IntoResponse {
    let sess = get_session(&state, &headers);
    Json(serde_json::json!({
        "signedIn": sess.is_some(),
        "email": sess.map(|s| s.email)
    }))
}

pub async fn auth_logout() -> Response {
    let mut r = Json(serde_json::json!({ "ok": true })).into_response();
    r.headers_mut().append(
        header::SET_COOKIE,
        HeaderValue::from_static("warmap_sess=; Path=/; Max-Age=0"),
    );
    r.headers_mut().append(
        header::SET_COOKIE,
        HeaderValue::from_static("warmap_sid=; Path=/; Max-Age=0"),
    );
    r
}
