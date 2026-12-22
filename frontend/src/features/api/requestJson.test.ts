import { beforeEach, describe, expect, it, vi } from 'vitest'
import { fetchWithTokenRefresh } from './fetchWithTokenRefresh'
import { requestJson } from './requestJson'

vi.mock('./fetchWithTokenRefresh')

describe('requestJson', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('成功したら、返ってきたJSONを返す', async () => {
    vi.mocked(fetchWithTokenRefresh).mockResolvedValue(Response.json({ id: 1, title: '買い物' }))

    const result = await requestJson('/api/tasks', { method: 'GET' }, '失敗しました')

    expect(result).toEqual({ id: 1, title: '買い物' })
    expect(fetchWithTokenRefresh).toHaveBeenCalledWith('/api/tasks', { method: 'GET' })
  })

  it('成功して中身がなければ、nullを返す', async () => {
    vi.mocked(fetchWithTokenRefresh).mockResolvedValue(new Response(null, { status: 204 }))

    const result = await requestJson('/api/tasks/1', { method: 'DELETE' }, '失敗しました')

    expect(result).toBeNull()
  })

  it('エラーの応答なら、サーバーのメッセージで例外を投げる', async () => {
    vi.mocked(fetchWithTokenRefresh).mockResolvedValue(
      Response.json({ message: 'タスクが見つかりません' }, { status: 404 }),
    )

    await expect(
      requestJson('/api/tasks/1', { method: 'DELETE' }, '失敗しました'),
    ).rejects.toThrow('タスクが見つかりません')
  })

  it('エラーの応答にメッセージがなければ、渡したメッセージで例外を投げる', async () => {
    vi.mocked(fetchWithTokenRefresh).mockResolvedValue(Response.json({}, { status: 500 }))

    await expect(requestJson('/api/tasks', { method: 'GET' }, '失敗しました')).rejects.toThrow(
      '失敗しました',
    )
  })

  it('エラーの応答がJSONでなければ、渡したメッセージで例外を投げる', async () => {
    vi.mocked(fetchWithTokenRefresh).mockResolvedValue(new Response('<html>', { status: 500 }))

    await expect(requestJson('/api/tasks', { method: 'GET' }, '失敗しました')).rejects.toThrow(
      '失敗しました',
    )
  })

  it('サーバーにつながらなければ、接続できないことを伝える例外を投げる', async () => {
    vi.mocked(fetchWithTokenRefresh).mockRejectedValue(new TypeError('Failed to fetch'))

    await expect(requestJson('/api/tasks', { method: 'GET' }, '失敗しました')).rejects.toThrow(
      'サーバーに接続できませんでした',
    )
  })
})
