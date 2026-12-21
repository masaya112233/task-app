// CSRF トークンが入っている Cookie と、送るときのヘッダーの名前（Spring Security の決まり）
const CSRF_COOKIE = 'XSRF-TOKEN'
const CSRF_HEADER = 'X-XSRF-TOKEN'

// ブラウザの Cookie から CSRF トークンを探す（なければ null）
function readCsrfCookie(): string | null {
  // document.cookie は "a=1; b=2" のような 1 つの文字列なので、"; " で分けて探す
  const found = document.cookie
    .split('; ')
    .find((cookie) => cookie.startsWith(`${CSRF_COOKIE}=`))
  // "XSRF-TOKEN=" の後ろの部分が値
  return found ? decodeURIComponent(found.slice(CSRF_COOKIE.length + 1)) : null
}

// CSRF トークンを返す。Cookie になければ、サーバーから受け取ってから返す
async function getCsrfToken(): Promise<string | null> {
  const token = readCsrfCookie()
  if (token !== null) {
    return token
  }

  try {
    // 呼ぶと、サーバーが XSRF-TOKEN Cookie を付けて返してくれる
    await fetch('/api/auth/csrf')
  } catch {
    // つながらないときはトークンなしで進める（本体のリクエストが接続エラーになる）
    return null
  }
  return readCsrfCookie()
}

// GET 以外のリクエストの設定（init）に、CSRF トークンのヘッダーを足して返す
export async function withCsrf(init: RequestInit = {}): Promise<RequestInit> {
  // method を書かなかったときは GET 扱い
  const method = (init.method ?? 'GET').toUpperCase()
  // GET・HEAD はデータを変えない約束なので、サーバーも確かめない。ヘッダーはいらない
  if (method === 'GET' || method === 'HEAD') {
    return init
  }

  const token = await getCsrfToken()
  if (token === null) {
    return init
  }

  // 元のヘッダー（Content-Type など）を残したまま、CSRF のヘッダーを足す
  const headers = new Headers(init.headers)
  headers.set(CSRF_HEADER, token)
  return { ...init, headers }
}