import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { addCsrfHeader } from './csrf'

const fetchMock = vi.fn<typeof fetch>()

// 期限を 0 秒にすると、Cookie が消える
function clearCsrfCookie() {
  document.cookie = 'XSRF-TOKEN=; max-age=0'
}

function getCsrfHeader(init: RequestInit): string | null {
  return new Headers(init.headers).get('X-XSRF-TOKEN')
}

describe('addCsrfHeader', () => {
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
    clearCsrfCookie()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    clearCsrfCookie()
  })

  it.each([
    ['GET', { method: 'GET' }],
    ['HEAD', { method: 'HEAD' }],
    ['小文字のget', { method: 'get' }],
    ['methodの指定なし', {}],
  ])('データを変えないリクエスト（%s）には、何も足さない', async (_name, init) => {
    document.cookie = 'XSRF-TOKEN=csrf-token'

    expect(await addCsrfHeader(init)).toBe(init)
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it('設定を渡さなければ、空の設定を返す', async () => {
    expect(await addCsrfHeader()).toEqual({})
  })

  it.each(['POST', 'PUT', 'DELETE'])('%sには、Cookieのトークンをヘッダーに足す', async (method) => {
    document.cookie = 'XSRF-TOKEN=csrf-token'

    const result = await addCsrfHeader({ method })

    expect(getCsrfHeader(result)).toBe('csrf-token')
    // Cookie にあるので、サーバーには取りに行かない
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it('元のヘッダーや本文を残したまま、トークンを足す', async () => {
    document.cookie = 'XSRF-TOKEN=csrf-token'

    const result = await addCsrfHeader({
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: '{"title":"買い物"}',
    })

    expect(new Headers(result.headers).get('Content-Type')).toBe('application/json')
    expect(getCsrfHeader(result)).toBe('csrf-token')
    expect(result.method).toBe('POST')
    expect(result.body).toBe('{"title":"買い物"}')
  })

  it('ほかのCookieがあっても、CSRFのトークンだけを取り出す', async () => {
    document.cookie = 'OLD-XSRF-TOKEN=wrong'
    document.cookie = 'XSRF-TOKEN=csrf-token'

    expect(getCsrfHeader(await addCsrfHeader({ method: 'POST' }))).toBe('csrf-token')

    document.cookie = 'OLD-XSRF-TOKEN=; max-age=0'
  })

  it('Cookieの値が記号の変換をされていれば、元に戻して使う', async () => {
    document.cookie = 'XSRF-TOKEN=a%3Db'

    expect(getCsrfHeader(await addCsrfHeader({ method: 'POST' }))).toBe('a=b')
  })

  it('Cookieになければ、サーバーから受け取って使う', async () => {
    fetchMock.mockImplementation(async () => {
      document.cookie = 'XSRF-TOKEN=new-token'
      return new Response(null, { status: 204 })
    })

    const result = await addCsrfHeader({ method: 'POST' })

    expect(fetchMock).toHaveBeenCalledExactlyOnceWith('/api/auth/csrf')
    expect(getCsrfHeader(result)).toBe('new-token')
  })

  it('サーバーにつながらなければ、トークンなしで進める', async () => {
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'))
    const init = { method: 'POST' }

    expect(await addCsrfHeader(init)).toBe(init)
  })

  it('サーバーに聞いてもトークンがなければ、トークンなしで進める', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 500 }))
    const init = { method: 'POST' }

    expect(await addCsrfHeader(init)).toBe(init)
  })
})
