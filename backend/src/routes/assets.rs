//! `/v1/assets`: static client files (map JS/WASM libraries, glTF models, fonts, terrain data) that the
//! partner app downloads on first launch instead of shipping them inside the APK.
//!
//! The files live in a plain folder on the server (`CLIENT_ASSETS_DIR`, default `client-assets`, see
//! `scripts/fetch-client-assets.sh`). `GET /v1/assets/manifest` lists every file with its size and SHA-256;
//! `GET /v1/assets/files/<path>` serves one of them. Both are public: the files are not secret.

use std::io::Read;
use std::path::{Component, Path as FsPath, PathBuf};
use std::sync::Mutex;
use std::time::{Duration, Instant};

use axum::{
    body::Body, extract::Path, http::header, response::Response, routing::get, Json, Router,
};
use serde_json::{json, Value};
use sha2::{Digest, Sha256};
use tokio_util::io::ReaderStream;

use crate::deps::AppState;
use crate::errors::ApiError;

const MANIFEST_TTL: Duration = Duration::from_secs(60);

static MANIFEST_CACHE: Mutex<Option<(Instant, Value)>> = Mutex::new(None);

pub fn router() -> Router<AppState> {
    Router::new()
        .route("/v1/assets/manifest", get(manifest))
        .route("/v1/assets/files/*path", get(file))
}

fn not_found() -> ApiError {
    ApiError::new(404, "NOT_FOUND")
}

fn assets_dir() -> PathBuf {
    PathBuf::from(
        std::env::var("CLIENT_ASSETS_DIR").unwrap_or_else(|_| "client-assets".to_string()),
    )
}

/// Accepts only plain relative paths (no `..`, no absolute paths, no hidden segments).
fn safe_rel(rel: &str) -> Option<PathBuf> {
    let mut out = PathBuf::new();
    for c in FsPath::new(rel).components() {
        match c {
            Component::Normal(p) => {
                if p.to_string_lossy().starts_with('.') {
                    return None;
                }
                out.push(p);
            }
            _ => return None,
        }
    }
    if out.as_os_str().is_empty() {
        None
    } else {
        Some(out)
    }
}

fn mime_of(path: &str) -> &'static str {
    let ext = path.rsplit('.').next().unwrap_or("").to_ascii_lowercase();
    match ext.as_str() {
        "js" | "mjs" => "text/javascript",
        "css" => "text/css",
        "json" => "application/json",
        "wasm" => "application/wasm",
        "glb" => "model/gltf-binary",
        "gltf" => "model/gltf+json",
        "ttf" => "font/ttf",
        "otf" => "font/otf",
        "woff2" => "font/woff2",
        "png" => "image/png",
        "webp" => "image/webp",
        "jpg" | "jpeg" => "image/jpeg",
        "html" => "text/html",
        _ => "application/octet-stream",
    }
}

fn sha256_file(path: &FsPath) -> std::io::Result<String> {
    let mut f = std::fs::File::open(path)?;
    let mut hasher = Sha256::new();
    let mut buf = vec![0u8; 64 * 1024];
    loop {
        let n = f.read(&mut buf)?;
        if n == 0 {
            break;
        }
        hasher.update(&buf[..n]);
    }
    Ok(hex::encode(hasher.finalize()))
}

/// Walks `root` and returns `{"version", "files": [{"path", "size", "sha256"}]}` sorted by path.
fn build_manifest(root: &FsPath) -> Value {
    let mut files: Vec<(String, u64, String)> = Vec::new();
    let mut stack = vec![root.to_path_buf()];
    while let Some(dir) = stack.pop() {
        let entries = match std::fs::read_dir(&dir) {
            Ok(e) => e,
            Err(_) => continue,
        };
        for entry in entries.flatten() {
            let name = entry.file_name().to_string_lossy().to_string();
            if name.starts_with('.') {
                continue;
            }
            let path = entry.path();
            let Ok(ft) = entry.file_type() else { continue };
            if ft.is_dir() {
                stack.push(path);
            } else if ft.is_file() {
                let Ok(rel) = path.strip_prefix(root) else {
                    continue;
                };
                let rel_str = rel
                    .components()
                    .map(|c| c.as_os_str().to_string_lossy().to_string())
                    .collect::<Vec<_>>()
                    .join("/");
                let size = entry.metadata().map(|m| m.len()).unwrap_or(0);
                if let Ok(sum) = sha256_file(&path) {
                    files.push((rel_str, size, sum));
                }
            }
        }
    }
    files.sort_by(|a, b| a.0.cmp(&b.0));
    let mut hasher = Sha256::new();
    for (p, s, h) in &files {
        hasher.update(format!("{p}:{s}:{h}\n").as_bytes());
    }
    let version = hex::encode(hasher.finalize())[..16].to_string();
    let list: Vec<Value> = files
        .iter()
        .map(|(p, s, h)| json!({"path": p, "size": s, "sha256": h}))
        .collect();
    json!({"version": version, "files": list})
}

fn cached_manifest() -> Option<Value> {
    let guard = MANIFEST_CACHE.lock().ok()?;
    let (at, v) = guard.as_ref()?;
    if at.elapsed() < MANIFEST_TTL {
        Some(v.clone())
    } else {
        None
    }
}

async fn manifest() -> Result<Json<Value>, ApiError> {
    if let Some(v) = cached_manifest() {
        return Ok(Json(v));
    }
    let root = assets_dir();
    let v = tokio::task::spawn_blocking(move || build_manifest(&root))
        .await
        .map_err(|_| ApiError::new(500, "INTERNAL"))?;
    if let Ok(mut guard) = MANIFEST_CACHE.lock() {
        *guard = Some((Instant::now(), v.clone()));
    }
    Ok(Json(v))
}

async fn file(Path(rel): Path<String>) -> Result<Response, ApiError> {
    let safe = safe_rel(&rel).ok_or_else(not_found)?;
    let full = assets_dir().join(&safe);
    let f = tokio::fs::File::open(&full)
        .await
        .map_err(|_| not_found())?;
    let meta = f.metadata().await.map_err(|_| not_found())?;
    if !meta.is_file() {
        return Err(not_found());
    }
    Response::builder()
        .status(200)
        .header(header::CONTENT_TYPE, mime_of(&rel))
        .header(header::CONTENT_LENGTH, meta.len())
        .header(header::CACHE_CONTROL, "public, max-age=300")
        .body(Body::from_stream(ReaderStream::new(f)))
        .map_err(|_| ApiError::new(500, "INTERNAL"))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn safe_rel_rejects_traversal_and_hidden() {
        assert!(safe_rel("../etc/passwd").is_none());
        assert!(safe_rel("/etc/passwd").is_none());
        assert!(safe_rel("a/../b").is_none());
        assert!(safe_rel(".env").is_none());
        assert!(safe_rel("").is_none());
        assert_eq!(
            safe_rel("map/lib/three.js"),
            Some(PathBuf::from("map/lib/three.js"))
        );
    }

    #[test]
    fn mime_types() {
        assert_eq!(mime_of("a/b.wasm"), "application/wasm");
        assert_eq!(mime_of("x.JS"), "text/javascript");
        assert_eq!(mime_of("noext"), "application/octet-stream");
    }
}
