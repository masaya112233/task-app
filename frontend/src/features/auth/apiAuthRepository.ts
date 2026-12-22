import { createJsonRequest } from '../api/createJsonRequest'
import { addCsrfHeader } from '../api/csrf'
import { fetchWithTokenRefresh } from '../api/fetchWithTokenRefresh'
import { ensureExpectedData, readJson, receiveResponse } from '../api/serverResponse'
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
    const response = await receiveResponse(async () =>
      fetch('/api/auth/login', await addCsrfHeader(createJsonRequest('POST', { email, password }))),
    )
    const data = await readJson(response, 'ログインに失敗しました')
    return ensureExpectedData(data, isUser)
  },

  async fetchCurrentUser() {
    const response = await receiveResponse(() => fetchWithTokenRefresh('/api/auth/me'))
    // 401 はエラーではなく「ログインしていない」という答えなので、例外にしない
    if (response.status === 401) {
      return null
    }
    const data = await readJson(response, 'ログイン状態の確認に失敗しました')
    return ensureExpectedData(data, isUser)
  },

  async logout() {
    const response = await receiveResponse(async () =>
      fetch('/api/auth/logout', await addCsrfHeader({ method: 'POST' })),
    )
    if (!response.ok) {
      throw new Error('ログアウトに失敗しました')
    }
  },
}
