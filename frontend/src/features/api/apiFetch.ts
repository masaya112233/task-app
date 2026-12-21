import { withCsrf } from './csrf'

// 実行中の refresh（なければ null）。
// API が同時にいくつも 401 になっても、refresh を 1 回だけにするために使う
let refreshing: Promise<boolean> | null = null
// ログインが切れたとき（refresh も失敗したとき）に呼ぶ関数。AuthProvider が登録する
let onUnauthorized: (() => void) | null = null

// ログインが切れたときに呼ぶ関数を登録する（null で登録を外す）
export function setUnauthorizedHandler(handler: (() => void) | null) {
  onUnauthorized = handler
}

// POST /api/auth/refresh を呼んで、トークンを作り直してもらう。成功したら true
async function refresh(): Promise<boolean> {
  try {
    const res = await fetch('/api/auth/refresh', await withCsrf({ method: 'POST' }))
    return res.ok
  } catch {
    // サーバーにつながらないときは、作り直し失敗として扱う
    return false
  }
}

// refresh を呼ぶ。すでに実行中なら、新しく呼ばずにその結果を一緒に待つ
function refreshOnce(): Promise<boolean> {
  if (refreshing === null) {
    refreshing = refresh().finally(() => {
      // 終わったら空に戻す（次に 401 になったときは、また refresh できるように）
      refreshing = null
    })
  }
  return refreshing
}

// fetch の代わりに使う関数。
// 401 が返ってきたら refresh して、成功したら同じリクエストを 1 回だけ送り直す
export async function apiFetch(url: string, init?: RequestInit): Promise<Response> {
  const res = await fetch(url, await withCsrf(init))

  // 401 以外（成功や、ほかのエラー）は、そのまま返す
  if (res.status !== 401) {
    return res
  }

  // 401 なら、トークンの作り直しを頼む
  const refreshed = await refreshOnce()

  // 作り直せなかった（＝本当にログインが切れている）なら、最初の 401 をそのまま返す
  if (!refreshed) {
    onUnauthorized?.()
    return res
  }

  // 作り直せたら、新しい Cookie で同じリクエストをもう一度送る（送り直しは 1 回だけ）
  return fetch(url, await withCsrf(init))
}