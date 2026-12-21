import { getErrorMessage } from '../api/getErrorMessage'
import { apiFetch } from '../api/apiFetch'
import type { AuthRepository, User } from './authRepository'
import { withCsrf } from '../api/csrf'

// サーバーから返ってきた値が User の形になっているか確かめる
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

// 認証の窓口の API 版（/api/... にリクエストを送る）
export const apiAuthRepository: AuthRepository = {
  async login(email, password) {
    let res: Response
    try {
      res = await fetch(
        '/api/auth/login',
        await withCsrf({
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ email, password }),
        }),
      )
    } catch {
      // サーバーにつながらないなど、通信そのものが失敗したとき
      throw new Error('サーバーに接続できませんでした')
    }

    // 中身が JSON でない場合（サーバーの不具合など）は null として扱う
    const data: unknown = await res.json().catch(() => null)

    // res.ok は HTTP ステータスが 200番台（成功）のとき true
    if (!res.ok) {
      throw new Error(getErrorMessage(data) ?? 'ログインに失敗しました')
    }
    if (!isUser(data)) {
      throw new Error('サーバーから予期しない応答がありました')
    }
    return data
  },

  async me() {
    let res: Response
    try {
      res = await apiFetch('/api/auth/me')
    } catch {
      throw new Error('サーバーに接続できませんでした')
    }

    // 401 は「エラー」ではなく「ログインしていない」という普通の答えなので、null を返す
    if (res.status === 401) {
      return null
    }

    const data: unknown = await res.json().catch(() => null)
    if (!res.ok) {
      throw new Error(getErrorMessage(data) ?? 'ログイン状態の確認に失敗しました')
    }
    if (!isUser(data)) {
      throw new Error('サーバーから予期しない応答がありました')
    }
    return data
  },

  async logout() {
    let res: Response
    try {
      // ログアウトにトークンの作り直しはいらないので、apiFetch ではなく fetch を使う
      res = await fetch('/api/auth/logout', await withCsrf({ method: 'POST' }))
    } catch {
      throw new Error('サーバーに接続できませんでした')
    }

    // 成功は 204（中身なし）なので、JSON は読まない
    if (!res.ok) {
      throw new Error('ログアウトに失敗しました')
    }
  },
}
