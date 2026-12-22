import { addCsrfHeader } from './csrf'

let ongoingRefresh: Promise<boolean> | null = null
let sessionExpiredHandler: (() => void) | null = null

// ログインが切れたときに呼ぶ関数を登録する（null で登録を外す）
export function setSessionExpiredHandler(handler: (() => void) | null) {
  sessionExpiredHandler = handler
}

// サーバーにトークンの作り直しを頼み、成功したかどうかを返す
async function requestTokenRefresh(): Promise<boolean> {
  try {
    const response = await fetch('/api/auth/refresh', await addCsrfHeader({ method: 'POST' }))
    return response.ok
  } catch {
    return false
  }
}

// トークンを作り直す。すでに作り直している途中なら、新しく頼まずにその結果を待つ
// （リフレッシュトークンは一度しか使えず、同時に2回送ると片方が失敗するため）
function refreshTokenOnce(): Promise<boolean> {
  if (ongoingRefresh === null) {
    ongoingRefresh = requestTokenRefresh().finally(() => {
      ongoingRefresh = null
    })
  }
  return ongoingRefresh
}

// サーバーと通信する。401 が返ったらトークンを作り直し、同じリクエストを1回だけ送り直す
export async function fetchWithTokenRefresh(url: string, init?: RequestInit): Promise<Response> {
  const response = await fetch(url, await addCsrfHeader(init))
  if (response.status !== 401) {
    return response
  }

  const isRefreshed = await refreshTokenOnce()
  if (!isRefreshed) {
    sessionExpiredHandler?.()
    return response
  }
  return fetch(url, await addCsrfHeader(init))
}
