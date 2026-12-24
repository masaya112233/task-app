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