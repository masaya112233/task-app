import { requestJson } from '../api/requestJson'
import type { UserRepository } from './userRepository'

// UserRepository の中身。サーバーの API と通信する
export const apiUserRepository: UserRepository = {
  async createUser(email, password) {
    await requestJson(
      '/api/users',
      {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password }),
      },
      'ユーザーの登録に失敗しました',
    )
  },

  async changePassword(currentPassword, newPassword) {
    await requestJson(
      '/api/users/me/password',
      {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ currentPassword, newPassword }),
      },
      'パスワードの変更に失敗しました',
    )
  },
}
