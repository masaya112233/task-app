// Spring Security が決めている名前
const CSRF_COOKIE_NAME = 'XSRF-TOKEN'
const CSRF_HEADER_NAME = 'X-XSRF-TOKEN'

// ブラウザの Cookie から CSRF トークンを読み取る（なければ null）
function readCsrfTokenFromCookie(): string | null {
  const csrfCookie = document.cookie
    .split('; ')
    .find((cookie) => cookie.startsWith(`${CSRF_COOKIE_NAME}=`))
  return csrfCookie ? decodeURIComponent(csrfCookie.slice(CSRF_COOKIE_NAME.length + 1)) : null
}

// CSRF トークンを用意する。Cookie になければサーバーに発行してもらう（できなければ null）
async function prepareCsrfToken(): Promise<string | null> {
  const existingToken = readCsrfTokenFromCookie()
  if (existingToken !== null) {
    return existingToken
  }

  try {
    await fetch('/api/auth/csrf')
  } catch {
    // ここでは止めない。続けて送る本来のリクエストが、接続エラーとして画面に伝わる
    return null
  }
  return readCsrfTokenFromCookie()
}

// データを変えるリクエスト（GET・HEAD 以外）の設定に、CSRF トークンのヘッダーを足して返す
export async function addCsrfHeader(init: RequestInit = {}): Promise<RequestInit> {
  const method = (init.method ?? 'GET').toUpperCase()
  if (method === 'GET' || method === 'HEAD') {
    return init
  }

  const csrfToken = await prepareCsrfToken()
  if (csrfToken === null) {
    return init
  }

  const headers = new Headers(init.headers)
  headers.set(CSRF_HEADER_NAME, csrfToken)
  return { ...init, headers }
}
