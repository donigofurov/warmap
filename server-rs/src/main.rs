mod auth;
mod sheets;

use std::{collections::HashMap, env, path::PathBuf, sync::Arc};

use axum::{
    extract::State,
    http::HeaderMap,
    routing::{get, post},
    Json, Router,
};
use rand::RngCore;
use serde_json::json;
use tokio::sync::Mutex;
use tower_http::services::{ServeDir, ServeFile};

#[derive(Clone)]
pub struct AppState {
    pub http: reqwest::Client,
    pub cookie_key: [u8; 32],
    pub google_client_id: Option<String>,
    pub google_client_secret: Option<String>,
    pub google_redirect_uri: Option<String>,
    pub is_prod: bool,
    pub sheet_locks: Arc<Mutex<HashMap<String, Arc<Mutex<()>>>>>,
}

impl AppState {
    pub fn oauth_creds(&self) -> Option<(String, String)> {
        match (&self.google_client_id, &self.google_client_secret) {
            (Some(id), Some(sec)) if !id.is_empty() && !sec.is_empty() => Some((id.clone(), sec.clone())),
            _ => None,
        }
    }

    pub async fn get_sheet_lock(&self, sheet_id: &str) -> Arc<Mutex<()>> {
        let mut map = self.sheet_locks.lock().await;
        map.entry(sheet_id.to_string())
            .or_insert_with(|| Arc::new(Mutex::new(())))
            .clone()
    }
}

async fn health(State(state): State<AppState>, headers: HeaderMap) -> Json<serde_json::Value> {
    Json(json!({
        "ok": true,
        "runtime": "rust",
        "oauthConfigured": state.oauth_creds().is_some(),
        "signedIn": auth::get_session(&state, &headers).is_some()
    }))
}

#[tokio::main]
async fn main() {
    let port: u16 = env::var("PORT").ok().and_then(|p| p.parse().ok()).unwrap_or(3000);
    let secret = env::var("SESSION_SECRET").unwrap_or_else(|_| {
        let mut bytes = [0u8; 32];
        rand::thread_rng().fill_bytes(&mut bytes);
        bytes.iter().map(|b| format!("{b:02x}")).collect()
    });

    let state = AppState {
        http: reqwest::Client::new(),
        cookie_key: auth::derive_key(&secret),
        google_client_id: env::var("GOOGLE_CLIENT_ID").ok(),
        google_client_secret: env::var("GOOGLE_CLIENT_SECRET").ok(),
        google_redirect_uri: env::var("GOOGLE_REDIRECT_URI").ok(),
        is_prod: env::var("NODE_ENV").as_deref() == Ok("production"),
        sheet_locks: Arc::new(Mutex::new(HashMap::new())),
    };

    let static_dir = PathBuf::from(env::var("STATIC_DIR").unwrap_or_else(|_| "docs/v3".to_string()));
    let index_file = static_dir.join("index.html");
    let desktop_file = static_dir.join("desktop.html");

    let app = Router::new()
        .route("/api/health", get(health))
        .route("/api/auth/google", get(auth::google_login))
        .route("/api/auth/google/callback", get(auth::google_callback))
        .route("/api/auth/me", get(auth::auth_me))
        .route("/api/auth/logout", post(auth::auth_logout))
        .route("/api/sheet/read", get(sheets::read_sheet))
        .route("/api/sheet/write", post(sheets::write_sheet))
        .route_service("/desktop", ServeFile::new(desktop_file.clone()))
        .route_service("/desktop/", ServeFile::new(desktop_file))
        .route_service("/mobile", ServeFile::new(index_file.clone()))
        .route_service("/mobile/", ServeFile::new(index_file.clone()))
        .fallback_service(ServeDir::new(static_dir).fallback(ServeFile::new(index_file)))
        .with_state(state);

    let addr = format!("0.0.0.0:{port}");
    println!("War Map Rust server listening on {addr}");
    let listener = tokio::net::TcpListener::bind(&addr).await.expect("bind port");
    axum::serve(listener, app).await.expect("serve");
}
