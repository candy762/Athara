//! `GET /v1/config`: remote UI configuration (strings, feature flags, design tokens) from the `app_config` table.
//! Returns one JSON object `{key: value, ...}` with an ETag, so clients can revalidate with `If-None-Match`.

use axum::{
    body::Body,
    extract::State,
    http::{header, HeaderMap, StatusCode},
    response::Response,
    routing::get,
    Router,
};
use serde_json::{Map, Value};
use sha2::{Digest, Sha256};
use sqlx::types::Json as Jsonb;

use crate::deps::AppState;
use crate::errors::ApiError;

pub fn router() -> Router<AppState> {
    Router::new().route("/v1/config", get(config))
}

async fn config(State(st): State<AppState>, headers: HeaderMap) -> Result<Response, ApiError> {
    let rows: Vec<(String, Jsonb<Value>)> =
        sqlx::query_as("SELECT key, value FROM app_config ORDER BY key")
            .fetch_all(&st.pool)
            .await?;
    let mut map = Map::new();
    for (k, v) in rows {
        map.insert(k, v.0);
    }
    let body =
        serde_json::to_vec(&Value::Object(map)).map_err(|_| ApiError::new(500, "INTERNAL"))?;
    let etag = format!("\"{}\"", &hex::encode(Sha256::digest(&body))[..16]);

    let unchanged = headers
        .get(header::IF_NONE_MATCH)
        .and_then(|v| v.to_str().ok())
        .map(|v| v == etag)
        .unwrap_or(false);
    let builder = Response::builder()
        .header(header::ETAG, &etag)
        .header(header::CACHE_CONTROL, "no-cache");
    let res = if unchanged {
        builder.status(StatusCode::NOT_MODIFIED).body(Body::empty())
    } else {
        builder
            .status(StatusCode::OK)
            .header(header::CONTENT_TYPE, "application/json")
            .body(Body::from(body))
    };
    res.map_err(|_| ApiError::new(500, "INTERNAL"))
}
