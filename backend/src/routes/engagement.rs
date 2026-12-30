//! Likes, saves, comments, reviews and product pictures for the personal app.

use axum::{
    body::{Body, Bytes},
    extract::{Path, State},
    http::{header, StatusCode},
    response::Response,
    routing::{get, put},
    Json, Router,
};
use serde_json::Value;

use crate::deps::{AppState, CurrentUser};
use crate::engagement::{self as svc, Mark};
use crate::errors::ApiError;
use crate::models::User;
use crate::routes::me::set_header;
use crate::validators::{self as v, bad};

pub fn router() -> Router<AppState> {
    Router::new()
        .route("/v1/posts/:post_id/like", put(like).delete(unlike))
        .route("/v1/posts/:post_id/save", put(save).delete(unsave))
        .route("/v1/posts/:post_id/comments", get(comments).post(add_comment))
        .route("/v1/partners/:partner_id/reviews", get(reviews))
        .route("/v1/partners/:partner_id/reviews/mine", put(put_review))
        .route("/v1/posts/:post_id/products/:image_id", get(product_image))
}

fn require_personal(user: &User) -> Result<(), ApiError> {
    if user.account_type == "PERSONAL" {
        Ok(())
    } else {
        Err(ApiError::new(403, "FORBIDDEN"))
    }
}

async fn mark(st: AppState, user: User, post_id: String, kind: Mark, on: bool) -> Result<Json<Value>, ApiError> {
    require_personal(&user)?;
    Ok(Json(svc::set_mark(&st.pool, &user, &post_id, kind, on).await?))
}

async fn like(State(st): State<AppState>, CurrentUser(u): CurrentUser, Path(id): Path<String>) -> Result<Json<Value>, ApiError> {
    mark(st, u, id, Mark::Like, true).await
}

async fn unlike(State(st): State<AppState>, CurrentUser(u): CurrentUser, Path(id): Path<String>) -> Result<Json<Value>, ApiError> {
    mark(st, u, id, Mark::Like, false).await
}

async fn save(State(st): State<AppState>, CurrentUser(u): CurrentUser, Path(id): Path<String>) -> Result<Json<Value>, ApiError> {
    mark(st, u, id, Mark::Save, true).await
}

async fn unsave(State(st): State<AppState>, CurrentUser(u): CurrentUser, Path(id): Path<String>) -> Result<Json<Value>, ApiError> {
    mark(st, u, id, Mark::Save, false).await
}

async fn comments(State(st): State<AppState>, CurrentUser(_u): CurrentUser, Path(id): Path<String>) -> Result<Json<Value>, ApiError> {
    Ok(Json(svc::comments(&st.pool, &id).await?))
}

async fn add_comment(
    State(st): State<AppState>,
    CurrentUser(user): CurrentUser,
    Path(post_id): Path<String>,
    body: Bytes,
) -> Result<(StatusCode, Json<Value>), ApiError> {
    require_personal(&user)?;
    st.limiters.post_create.check(&user.id)?;
    let json = crate::schemas::parse_json(&body);
    let text = v::short(json.get("body").and_then(Value::as_str), "body", 1000, true)?
        .ok_or_else(|| ApiError::from(bad("body", "REQUIRED")))?;
    Ok((StatusCode::CREATED, Json(svc::add_comment(&st.pool, &user, &post_id, &text).await?)))
}

async fn reviews(State(st): State<AppState>, CurrentUser(u): CurrentUser, Path(id): Path<String>) -> Result<Json<Value>, ApiError> {
    Ok(Json(svc::reviews(&st.pool, &u, &id).await?))
}

async fn put_review(
    State(st): State<AppState>,
    CurrentUser(user): CurrentUser,
    Path(partner_id): Path<String>,
    body: Bytes,
) -> Result<Json<Value>, ApiError> {
    require_personal(&user)?;
    st.limiters.post_create.check(&user.id)?;
    let json = crate::schemas::parse_json(&body);
    let rating = json
        .get("rating")
        .and_then(Value::as_i64)
        .filter(|r| (1..=5).contains(r))
        .ok_or_else(|| ApiError::from(bad("rating", "INVALID")))?;
    let text = v::short(json.get("body").and_then(Value::as_str), "body", 1000, true)?;
    svc::put_review(&st.pool, &user, &partner_id, rating as i32, text.as_deref()).await?;
    Ok(Json(serde_json::json!({})))
}

async fn product_image(
    State(st): State<AppState>,
    CurrentUser(_u): CurrentUser,
    Path((post_id, image_id)): Path<(String, String)>,
) -> Result<Response, ApiError> {
    let partner = svc::product_image_owner(&st.pool, &post_id, &image_id).await?;
    // Same object key as routes/showcase.rs.
    let bytes = st
        .storage
        .get(&format!("{partner}/showcase/{image_id}.jpg"), None)
        .await?
        .bytes()
        .await
        .map_err(|_| ApiError::internal())?;
    let mut res = Response::new(Body::from(bytes));
    set_header(&mut res, header::CONTENT_TYPE, "image/jpeg");
    set_header(&mut res, header::CACHE_CONTROL, "private, max-age=31536000, immutable");
    Ok(res)
}
