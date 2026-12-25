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