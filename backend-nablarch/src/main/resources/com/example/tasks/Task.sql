FIND_BY_USER_ID =
SELECT
    id,
    user_id,
    title,
    done
FROM
    tasks
WHERE
    user_id = :userId
ORDER BY
    created_at DESC

FIND_BY_ID_AND_USER_ID =
SELECT
    id,
    user_id,
    title,
    done,
    created_at,
    updated_at
FROM
    tasks
WHERE
    id = :id
    AND user_id = :userId