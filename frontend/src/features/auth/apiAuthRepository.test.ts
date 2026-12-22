import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { fetchWithTokenRefresh } from '../api/fetchWithTokenRefresh'
import { apiAuthRepository } from './apiAuthRepository'

vi.mock('../api/fetchWithTokenRefresh')

const fetchMock = vi.fn<typeof fetch>()
const taro = { id: 1, email: 'taro@example.com', role: 'USER' }

// User の形になっていない応答の例
const invalidUsers: [string, unknown][] = [
  ['null', null],
  ['文字列', 'taro'],
  ['idが文字列', { ...taro, id: '1' }],
  ['idがない', { email: taro.email, role: 'USER' }],
  ['emailが数字', { ...taro, email: 1 }],
  ['emailがない', { id: 1, role: 'USER' }],
  ['知らない権限', { ...taro, role: 'GUEST' }],
  ['権限がない', { id: 1, email: taro.email }],
]

describe('apiAuthRepository', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.stubGlobal('fetch', fetchMock)
    document.cookie = 'XSRF-TOKEN=csrf-token'
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  describe('login', () => {
    it.each(['USER', 'ADMIN'])('成功したら、ユーザー（%s）を返す', async (role) => {
      fetchMock.mockResolvedValue(Response.json({ ...taro, role }))

      expect(await apiAuthRepository.login('taro@example.com', 'password123')).toEqual({
        ...taro,
        role,
      })
    })

    it('メールアドレスとパスワードを、CSRFトークンを付けて送る', async () => {
      fetchMock.mockResolvedValue(Response.json(taro))

      await apiAuthRepository.login('taro@example.com', 'password123')

      const [url, init] = fetchMock.mock.calls[0]
      expect(url).toBe('/api/auth/login')
      expect(init?.method).toBe('POST')
      expect(init?.body).toBe(
        JSON.stringify({ email: 'taro@example.com', password: 'password123' }),
      )
      expect(new Headers(init?.headers).get('Content-Type')).toBe('application/json')
      expect(new Headers(init?.headers).get('X-XSRF-TOKEN')).toBe('csrf-token')
    })

    it('失敗したらサーバーのメッセージで例外を投げ、トークンの作り直しはしない', async () => {
      fetchMock.mockResolvedValue(
        Response.json(
          { message: 'メールアドレスまたはパスワードが正しくありません' },
          { status: 401 },
        ),
      )

      await expect(apiAuthRepository.login('a', 'b')).rejects.toThrow(
        'メールアドレスまたはパスワードが正しくありません',
      )
      expect(fetchMock).toHaveBeenCalledTimes(1)
      expect(fetchWithTokenRefresh).not.toHaveBeenCalled()
    })

    it('エラーの応答がJSONでなければ、決まったメッセージで例外を投げる', async () => {
      fetchMock.mockResolvedValue(new Response('<html>', { status: 500 }))

      await expect(apiAuthRepository.login('a', 'b')).rejects.toThrow('ログインに失敗しました')
    })

    it('サーバーにつながらなければ、接続できないことを伝える例外を投げる', async () => {
      fetchMock.mockRejectedValue(new TypeError('Failed to fetch'))

      await expect(apiAuthRepository.login('a', 'b')).rejects.toThrow(
        'サーバーに接続できませんでした',
      )
    })

    it.each(invalidUsers)('応答の形が違えば（%s）、例外を投げる', async (_name, invalid) => {
      fetchMock.mockResolvedValue(Response.json(invalid))

      await expect(apiAuthRepository.login('a', 'b')).rejects.toThrow(
        'サーバーから予期しない応答がありました',
      )
    })
  })

  describe('fetchCurrentUser', () => {
    it('ログイン中なら、ユーザーを返す', async () => {
      vi.mocked(fetchWithTokenRefresh).mockResolvedValue(Response.json(taro))

      expect(await apiAuthRepository.fetchCurrentUser()).toEqual(taro)
      expect(fetchWithTokenRefresh).toHaveBeenCalledWith('/api/auth/me')
    })

    it('401なら、例外ではなくnullを返す', async () => {
      vi.mocked(fetchWithTokenRefresh).mockResolvedValue(
        Response.json({ message: 'ログインしていません' }, { status: 401 }),
      )

      expect(await apiAuthRepository.fetchCurrentUser()).toBeNull()
    })

    it('401以外のエラーなら、サーバーのメッセージで例外を投げる', async () => {
      vi.mocked(fetchWithTokenRefresh).mockResolvedValue(
        Response.json({ message: '調子が悪いようです' }, { status: 500 }),
      )

      await expect(apiAuthRepository.fetchCurrentUser()).rejects.toThrow('調子が悪いようです')
    })

    it('エラーの応答がJSONでなければ、決まったメッセージで例外を投げる', async () => {
      vi.mocked(fetchWithTokenRefresh).mockResolvedValue(new Response('<html>', { status: 500 }))

      await expect(apiAuthRepository.fetchCurrentUser()).rejects.toThrow('ログイン状態の確認に失敗しました')
    })

    it('サーバーにつながらなければ、接続できないことを伝える例外を投げる', async () => {
      vi.mocked(fetchWithTokenRefresh).mockRejectedValue(new TypeError('Failed to fetch'))

      await expect(apiAuthRepository.fetchCurrentUser()).rejects.toThrow('サーバーに接続できませんでした')
    })

    it('応答の形が違えば、例外を投げる', async () => {
      vi.mocked(fetchWithTokenRefresh).mockResolvedValue(Response.json({}))

      await expect(apiAuthRepository.fetchCurrentUser()).rejects.toThrow('サーバーから予期しない応答がありました')
    })
  })

  describe('logout', () => {
    it('CSRFトークンを付けて送り、トークンの作り直しはしない', async () => {
      fetchMock.mockResolvedValue(new Response(null, { status: 204 }))

      await apiAuthRepository.logout()

      const [url, init] = fetchMock.mock.calls[0]
      expect(url).toBe('/api/auth/logout')
      expect(init?.method).toBe('POST')
      expect(new Headers(init?.headers).get('X-XSRF-TOKEN')).toBe('csrf-token')
      expect(fetchWithTokenRefresh).not.toHaveBeenCalled()
    })

    it('エラーの応答なら、例外を投げる', async () => {
      fetchMock.mockResolvedValue(new Response(null, { status: 500 }))

      await expect(apiAuthRepository.logout()).rejects.toThrow('ログアウトに失敗しました')
    })

    it('サーバーにつながらなければ、接続できないことを伝える例外を投げる', async () => {
      fetchMock.mockRejectedValue(new TypeError('Failed to fetch'))

      await expect(apiAuthRepository.logout()).rejects.toThrow('サーバーに接続できませんでした')
    })
  })
})
