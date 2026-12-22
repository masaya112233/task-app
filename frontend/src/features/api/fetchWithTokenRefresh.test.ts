import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { fetchWithTokenRefresh, setSessionExpiredHandler } from './fetchWithTokenRefresh'

const fetchMock = vi.fn<typeof fetch>()

describe('fetchWithTokenRefresh', () => {
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
    document.cookie = 'XSRF-TOKEN=csrf-token'
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    setSessionExpiredHandler(null)
  })

  it('401なら、トークンを作り直して同じリクエストを送り直す', async () => {
    fetchMock
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(new Response(null, { status: 200 }))
      .mockResolvedValueOnce(Response.json([]))

    const res = await fetchWithTokenRefresh('/api/tasks')

    expect(res.status).toBe(200)
    expect(fetchMock.mock.calls.map(([url]) => url)).toEqual([
      '/api/tasks',
      '/api/auth/refresh',
      '/api/tasks',
    ])
  })

  it('401以外なら、送り直さずにそのまま返す', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 404 }))

    const res = await fetchWithTokenRefresh('/api/tasks/1')

    expect(res.status).toBe(404)
    expect(fetchMock).toHaveBeenCalledTimes(1)
  })

  it('作り直しにも失敗したら、ログイン切れを知らせて401を返す', async () => {
    const handleSessionExpired = vi.fn()
    setSessionExpiredHandler(handleSessionExpired)
    fetchMock.mockResolvedValue(new Response(null, { status: 401 }))

    const res = await fetchWithTokenRefresh('/api/tasks')

    expect(res.status).toBe(401)
    expect(handleSessionExpired).toHaveBeenCalledTimes(1)
    // 最初のリクエストと作り直しの2回だけで、送り直しはしない
    expect(fetchMock).toHaveBeenCalledTimes(2)
  })

  it('同時に2つが401になっても、作り直しは1回だけ行う', async () => {
    fetchMock
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValue(new Response(null, { status: 200 }))

    await Promise.all([fetchWithTokenRefresh('/api/tasks'), fetchWithTokenRefresh('/api/auth/me')])

    const refreshCalls = fetchMock.mock.calls.filter(([url]) => url === '/api/auth/refresh')
    expect(refreshCalls).toHaveLength(1)
  })

  it('送り直すときも、元のメソッドと本文とCSRFトークンを付ける', async () => {
    fetchMock
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(new Response(null, { status: 200 }))
      .mockResolvedValueOnce(Response.json({}))

    await fetchWithTokenRefresh('/api/tasks', { method: 'POST', body: '{"title":"買い物"}' })

    const [url, init] = fetchMock.mock.calls[2]
    expect(url).toBe('/api/tasks')
    expect(init?.method).toBe('POST')
    expect(init?.body).toBe('{"title":"買い物"}')
    expect(new Headers(init?.headers).get('X-XSRF-TOKEN')).toBe('csrf-token')
  })

  it('送り直しても401なら、もう一度は送り直さない', async () => {
    fetchMock
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(new Response(null, { status: 200 }))
      .mockResolvedValue(new Response(null, { status: 401 }))

    const res = await fetchWithTokenRefresh('/api/tasks')

    expect(res.status).toBe(401)
    expect(fetchMock).toHaveBeenCalledTimes(3)
  })

  it('作り直しのときにサーバーにつながらなければ、ログイン切れとして扱う', async () => {
    const handleSessionExpired = vi.fn()
    setSessionExpiredHandler(handleSessionExpired)
    fetchMock
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockRejectedValueOnce(new TypeError('Failed to fetch'))

    const res = await fetchWithTokenRefresh('/api/tasks')

    expect(res.status).toBe(401)
    expect(handleSessionExpired).toHaveBeenCalledTimes(1)
  })

  it('作り直しが終わった後に、また401になったら、もう一度作り直す', async () => {
    fetchMock.mockImplementation(async (url) => {
      return new Response(null, { status: url === '/api/auth/refresh' ? 200 : 401 })
    })

    await fetchWithTokenRefresh('/api/tasks')
    await fetchWithTokenRefresh('/api/tasks')

    const refreshCalls = fetchMock.mock.calls.filter(([url]) => url === '/api/auth/refresh')
    expect(refreshCalls).toHaveLength(2)
  })

  it('最初の通信がつながらなければ、作り直しをせずに例外が伝わる', async () => {
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'))

    await expect(fetchWithTokenRefresh('/api/tasks')).rejects.toThrow('Failed to fetch')
    expect(fetchMock).toHaveBeenCalledTimes(1)
  })
})
