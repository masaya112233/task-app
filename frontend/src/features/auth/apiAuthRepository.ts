import { addCsrfHeader } from '../api/csrf'
import { fetchWithTokenRefresh } from '../api/fetchWithTokenRefresh'
import { getErrorMessage } from '../api/getErrorMessage'
import type { AuthRepository, User } from './authRepository'

// サーバーから返ってきた値が、ユーザーの形になっているか確かめる
function isUser(value: unknown): value is User {
  return (
    typeof value === 'object' &&
    value !== null &&
    'id' in value &&
    typeof value.id === 'number' &&
    'email' in value &&
    typeof value.email === 'string' &&
    'role' in value &&
    (value.role === 'ADMIN' || value.role === 'USER')
  )
}

// AuthRepository の中身。サーバーの API と通信する。
// ログインとログアウトではトークンの作り直しがいらないので、fetch をそのまま使う
export const apiAuthRepository: AuthRepository = {
  async login(email, password) {
    let response: Response
    try {
      response = await fetch(
        '/api/auth/login',
        await addCsrfHeader({
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ email, password }),
        }),
      )
    } catch {
      throw new Error('サーバーに接続できませんでした')
    }

    const data: unknown = await response.json().catch(() => null)

    if (!response.ok) {
      throw new Error(getErrorMessage(data) ?? 'ログインに失敗しました')
    }
    if (!isUser(data)) {
      throw new Error('サーバーから予期しない応答がありました')
    }
    return data
  },

  async fetchCurrentUser() {
    let response: Response
    try {
      response = await fetchWithTokenRefresh('/api/auth/me')
    } catch {
      throw new Error('サーバーに接続できませんでした')
    }

    // 401 はエラーではなく「ログインしていない」という答えなので、例外にしない
    if (response.status === 401) {
      return null
    }

    const data: unknown = await response.json().catch(() => null)
    if (!response.ok) {
      throw new Error(getErrorMessage(data) ?? 'ログイン状態の確認に失敗しました')
    }
    if (!isUser(data)) {
      throw new Error('サーバーから予期しない応答がありました')
    }
    return data
  },

  async logout() {
    let response: Response
    try {
      response = await fetch('/api/auth/logout', await addCsrfHeader({ method: 'POST' }))
    } catch {
      throw new Error('サーバーに接続できませんでした')
    }

    if (!response.ok) {
      throw new Error('ログアウトに失敗しました')
    }
  },
}
