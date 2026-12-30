//! What the personal app adds on top of a post: likes, saves, comments, partner reviews, and the call-to-action, offer and
//! products the partner app syncs in `showcase_cards` (a post's card has `data.remoteId` = post id; its products are the
//! caption-less cards with the same `data.scope`).

// Row tuples are read once, right where they are queried.
#![allow(clippy::type_complexity)]

use std::collections::HashMap;

use serde_json::{json, Value};
use sqlx::{types::Json, PgPool};

use crate::db::now;
use crate::errors::ApiError;
use crate::models::User;

const MAX_PRODUCTS: usize = 30;

fn not_found() -> ApiError {
    ApiError::new(404, "NOT_FOUND")
}

fn text<'a>(v: &'a Value, key: &str) -> &'a str {
    v.get(key).and_then(Value::as_str).unwrap_or("").trim()
}

async fn require_post(pool: &PgPool, post_id: &str) -> Result<(), ApiError> {
    let found: Option<(i32,)> = sqlx::query_as("SELECT 1 FROM posts WHERE id = $1")
        .bind(post_id)
        .fetch_optional(pool)
        .await?;
    found.map(|_| ()).ok_or_else(not_found)
}

async fn counts(pool: &PgPool, sql: &str, ids: &[String]) -> Result<HashMap<String, i64>, sqlx::Error> {
    let rows: Vec<(String, i64)> = sqlx::query_as(sql).bind(ids).fetch_all(pool).await?;
    Ok(rows.into_iter().collect())
}

async fn mine(pool: &PgPool, sql: &str, user_id: &str, ids: &[String]) -> Result<Vec<String>, sqlx::Error> {
    sqlx::query_scalar(sql).bind(user_id).bind(ids).fetch_all(pool).await
}

/// Adds the engagement and business fields to the `posts` of a feed page.
pub async fn decorate(pool: &PgPool, base_url: &str, user_id: &str, feed: &mut Value) -> Result<(), ApiError> {
    let Some(posts) = feed.get_mut("posts").and_then(Value::as_array_mut) else {
        return Ok(());
    };
    let ids: Vec<String> = posts.iter().map(|p| text(p, "id").to_owned()).collect();
    let partners: Vec<String> = posts.iter().map(|p| text(&p["author"], "id").to_owned()).collect();

    let likes = counts(pool, "SELECT post_id, COUNT(*) FROM post_likes WHERE post_id = ANY($1) GROUP BY post_id", &ids).await?;
    let comments = counts(pool, "SELECT post_id, COUNT(*) FROM post_comments WHERE post_id = ANY($1) GROUP BY post_id", &ids).await?;
    let liked = mine(pool, "SELECT post_id FROM post_likes WHERE user_id = $1 AND post_id = ANY($2)", user_id, &ids).await?;
    let saved = mine(pool, "SELECT post_id FROM post_saves WHERE user_id = $1 AND post_id = ANY($2)", user_id, &ids).await?;

    let ratings: Vec<(String, f64, i64)> = sqlx::query_as(
        "SELECT partner_id, AVG(rating)::FLOAT8, COUNT(*) FROM reviews WHERE partner_id = ANY($1) GROUP BY partner_id",
    )
    .bind(&partners)
    .fetch_all(pool)
    .await?;

    let cards: Vec<(String, String, Json<Value>)> = sqlx::query_as(
        "SELECT p.id, p.partner_id, c.data FROM posts p JOIN showcase_cards c \
         ON c.partner_id = p.partner_id AND c.data->>'remoteId' = p.id WHERE p.id = ANY($1)",
    )
    .bind(&ids)
    .fetch_all(pool)
    .await?;
    let scopes: Vec<String> = cards
        .iter()
        .map(|c| text(&c.2 .0, "scope").to_owned())
        .filter(|s| !s.is_empty())
        .collect();
    let entries: Vec<(String, Json<Value>, Option<String>, Json<Vec<String>>)> = sqlx::query_as(
        "SELECT partner_id, data, cover_image_id, image_ids FROM showcase_cards \
         WHERE partner_id = ANY($1) AND data->>'scope' = ANY($2) AND btrim(COALESCE(data->>'tagline', '')) = '' \
         ORDER BY updated_at DESC",
    )
    .bind(&partners)
    .bind(&scopes)
    .fetch_all(pool)
    .await?;

    for post in posts.iter_mut() {
        let id = text(post, "id").to_owned();
        let partner = text(&post["author"], "id").to_owned();
        post["likeCount"] = json!(likes.get(&id).copied().unwrap_or(0));
        post["commentCount"] = json!(comments.get(&id).copied().unwrap_or(0));
        post["liked"] = json!(liked.contains(&id));
        post["saved"] = json!(saved.contains(&id));
        let rating = ratings.iter().find(|r| r.0 == partner);
        post["rating"] = json!(rating.map(|r| (r.1 * 10.0).round() / 10.0));
        post["ratingCount"] = json!(rating.map_or(0, |r| r.2));

        let Some((_, _, Json(data))) = cards.iter().find(|c| c.0 == id) else {
            continue;
        };
        if let Some(category) = data["categories"][0].as_str() {
            post["category"] = json!(category);
        }
        if !text(data, "ctaType").is_empty() {
            post["cta"] = json!({
                "type": text(data, "ctaType"), "label": text(data, "ctaLabel"),
                "value": text(data, "ctaValue"), "color": text(data, "ctaColor"),
            });
        }
        let details = &data["details"];
        if !text(details, "promo").is_empty() {
            post["offer"] = json!({"title": text(details, "promo"), "endDate": text(details, "endDate")});
        }

        // Products: the post's own Showcase entries first; without any, the names typed in the post details.
        let scope = text(data, "scope");
        let mut products: Vec<Value> = entries
            .iter()
            .filter(|e| !scope.is_empty() && e.0 == partner && text(&e.1 .0, "scope") == scope)
            .map(|(_, Json(d), cover, Json(images))| {
                let image = cover.as_ref().or_else(|| images.first());
                json!({
                    "name": text(d, "header"),
                    "price": d.get("price").and_then(Value::as_f64),
                    "imageUrl": image.map(|i| format!("{base_url}/v1/posts/{id}/products/{i}")),
                })
            })
            .collect();
        if products.is_empty() {
            products = ["items", "specialties", "services", "roomTypes"]
                .iter()
                .flat_map(|k| text(details, k).split('\n'))
                .map(str::trim)
                .filter(|n| !n.is_empty())
                .map(|n| json!({"name": n, "price": null, "imageUrl": null}))
                .collect();
        }
        products.truncate(MAX_PRODUCTS);
        post["products"] = json!(products);
    }
    Ok(())
}

/// The partner id that owns `image_id`, only when the image belongs to a product of this post.
pub async fn product_image_owner(pool: &PgPool, post_id: &str, image_id: &str) -> Result<String, ApiError> {
    let found: Option<(String,)> = sqlx::query_as(
        "SELECT p.partner_id FROM posts p \
         JOIN showcase_cards post ON post.partner_id = p.partner_id AND post.data->>'remoteId' = p.id \
         JOIN showcase_cards item ON item.partner_id = p.partner_id AND item.data->>'scope' = post.data->>'scope' \
         WHERE p.id = $1 AND COALESCE(post.data->>'scope', '') <> '' \
         AND btrim(COALESCE(item.data->>'tagline', '')) = '' \
         AND (item.cover_image_id = $2 OR item.image_ids ? $2) LIMIT 1",
    )
    .bind(post_id)
    .bind(image_id)
    .fetch_optional(pool)
    .await?;
    found.map(|f| f.0).ok_or_else(not_found)
}

#[derive(Clone, Copy)]
pub enum Mark {
    Like,
    Save,
}

/// Likes or saves (or undoes it); returns the new state and, for likes, the total.
pub async fn set_mark(pool: &PgPool, user: &User, post_id: &str, mark: Mark, on: bool) -> Result<Value, ApiError> {
    require_post(pool, post_id).await?;
    let (insert, delete) = match mark {
        Mark::Like => (
            "INSERT INTO post_likes (post_id, user_id, created_at) VALUES ($1, $2, $3) ON CONFLICT DO NOTHING",
            "DELETE FROM post_likes WHERE post_id = $1 AND user_id = $2",
        ),
        Mark::Save => (
            "INSERT INTO post_saves (post_id, user_id, created_at) VALUES ($1, $2, $3) ON CONFLICT DO NOTHING",
            "DELETE FROM post_saves WHERE post_id = $1 AND user_id = $2",
        ),
    };
    let query = if on {
        sqlx::query(insert).bind(post_id).bind(&user.id).bind(now())
    } else {
        sqlx::query(delete).bind(post_id).bind(&user.id)
    };
    query.execute(pool).await?;
    let count: i64 = sqlx::query_scalar("SELECT COUNT(*) FROM post_likes WHERE post_id = $1")
        .bind(post_id)
        .fetch_one(pool)
        .await?;
    Ok(json!({"active": on, "likeCount": count}))
}

/// The newest 100 comments, oldest first.
pub async fn comments(pool: &PgPool, post_id: &str) -> Result<Value, ApiError> {
    require_post(pool, post_id).await?;
    let rows: Vec<(String, String, String, i64)> = sqlx::query_as(
        "SELECT c.id, u.display_name, c.body, c.created_at FROM post_comments c JOIN users u ON u.id = c.user_id \
         WHERE c.post_id = $1 ORDER BY c.created_at DESC, c.id DESC LIMIT 100",
    )
    .bind(post_id)
    .fetch_all(pool)
    .await?;
    let items: Vec<Value> = rows
        .into_iter()
        .rev()
        .map(|(id, author, body, at)| json!({"id": id, "author": author, "body": body, "createdAt": at}))
        .collect();
    Ok(json!({"comments": items}))
}

pub async fn add_comment(pool: &PgPool, user: &User, post_id: &str, body: &str) -> Result<Value, ApiError> {
    require_post(pool, post_id).await?;
    let id = uuid::Uuid::new_v4().simple().to_string();
    let at = now();
    sqlx::query("INSERT INTO post_comments (id, post_id, user_id, body, created_at) VALUES ($1, $2, $3, $4, $5)")
        .bind(&id)
        .bind(post_id)
        .bind(&user.id)
        .bind(body)
        .bind(at)
        .execute(pool)
        .await?;
    Ok(json!({"id": id, "author": user.display_name, "body": body, "createdAt": at}))
}

async fn require_partner_account(pool: &PgPool, partner_id: &str) -> Result<(), ApiError> {
    let found: Option<(i32,)> = sqlx::query_as("SELECT 1 FROM users WHERE id = $1 AND account_type = 'PARTNER'")
        .bind(partner_id)
        .fetch_optional(pool)
        .await?;
    found.map(|_| ()).ok_or_else(not_found)
}

/// The newest 100 reviews of a partner.
pub async fn reviews(pool: &PgPool, user: &User, partner_id: &str) -> Result<Value, ApiError> {
    require_partner_account(pool, partner_id).await?;
    let rows: Vec<(String, i32, Option<String>, i64, Option<String>, Option<String>)> = sqlx::query_as(
        "SELECT r.id, r.rating, r.body, r.created_at, u.display_name, r.reviewer_id FROM reviews r \
         LEFT JOIN users u ON u.id = r.reviewer_id WHERE r.partner_id = $1 ORDER BY r.created_at DESC, r.id DESC LIMIT 100",
    )
    .bind(partner_id)
    .fetch_all(pool)
    .await?;
    let items: Vec<Value> = rows
        .into_iter()
        .map(|(id, rating, body, at, author, reviewer)| {
            json!({"id": id, "rating": rating, "body": body, "createdAt": at, "author": author,
                   "mine": reviewer.as_deref() == Some(user.id.as_str())})
        })
        .collect();
    Ok(json!({"reviews": items}))
}

/// One review per traveler and partner: sending again replaces it.
pub async fn put_review(pool: &PgPool, user: &User, partner_id: &str, rating: i32, body: Option<&str>) -> Result<(), ApiError> {
    require_partner_account(pool, partner_id).await?;
    let mut tx = pool.begin().await?;
    // Serialises two sends from the same traveler, so they cannot both insert.
    sqlx::query("SELECT pg_advisory_xact_lock(hashtext($1))")
        .bind(format!("review:{partner_id}:{}", user.id))
        .execute(&mut *tx)
        .await?;
    let updated = sqlx::query("UPDATE reviews SET rating = $1, body = $2, created_at = $3 WHERE partner_id = $4 AND reviewer_id = $5")
        .bind(rating)
        .bind(body)
        .bind(now())
        .bind(partner_id)
        .bind(&user.id)
        .execute(&mut *tx)
        .await?
        .rows_affected();
    if updated == 0 {
        sqlx::query("INSERT INTO reviews (id, partner_id, reviewer_id, rating, body, created_at) VALUES ($1, $2, $3, $4, $5, $6)")
            .bind(uuid::Uuid::new_v4().simple().to_string())
            .bind(partner_id)
            .bind(&user.id)
            .bind(rating)
            .bind(body)
            .bind(now())
            .execute(&mut *tx)
            .await?;
    }
    tx.commit().await?;
    Ok(())
}
