FIND_VALID_BY_TOKEN_HASH =
SELECT
    id,
    user_id,
    token_hash,
    expires_at,
    created_at
FROM
    refresh_tokens
WHERE
    token_hash = :tokenHash
    AND expires_at > :now

FIND_BY_USER_ID =
SELECT
    id,
    user_id,
    token_hash,
    expires_at,
    created_at
FROM
    refresh_tokens
WHERE
    user_id = :userId