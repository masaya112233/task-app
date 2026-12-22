import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { apiFetch, setUnauthorizedHandler } from './apiFetch'

const fetchMock = vi.fn<typeof fetch>()

describe('apiFetch', () => {
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
    document.cookie = 'XSRF-TOKEN=csrf-token'
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    setUnauthorizedHandler(null)
  })

  it('401なら、トークンを作り直して同じリクエストを送り直す', async () => {
    fetchMock
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(new Response(null, { status: 200 }))
      .mockResolvedValueOnce(Response.json([]))

    const res = await apiFetch('/api/tasks')

    expect(res.status).toBe(200)
    expect(fetchMock.mock.calls.map(([url]) => url)).toEqual([
      '/api/tasks',
      '/api/auth/refresh',
      '/api/tasks',
    ])
  })

  it('401以外なら、送り直さずにそのまま返す', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 404 }))

    const res = await apiFetch('/api/tasks/1')

    expect(res.status).toBe(404)
    expect(fetchMock).toHaveBeenCalledTimes(1)
  })

  it('作り直しにも失敗したら、ログイン切れを知らせて401を返す', async () => {
    const handleUnauthorized = vi.fn()
    setUnauthorizedHandler(handleUnauthorized)
    fetchMock.mockResolvedValue(new Response(null, { status: 401 }))

    const res = await apiFetch('/api/tasks')

    expect(res.status).toBe(401)
    expect(handleUnauthorized).toHaveBeenCalledTimes(1)
    // 最初のリクエストと作り直しの2回だけで、送り直しはしない
    expect(fetchMock).toHaveBeenCalledTimes(2)
  })

  it('同時に2つが401になっても、作り直しは1回だけ行う', async () => {
    fetchMock
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValue(new Response(null, { status: 200 }))

    await Promise.all([apiFetch('/api/tasks'), apiFetch('/api/auth/me')])

    const refreshCalls = fetchMock.mock.calls.filter(([url]) => url === '/api/auth/refresh')
    expect(refreshCalls).toHaveLength(1)
  })
})
