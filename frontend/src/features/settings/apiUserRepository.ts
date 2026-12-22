import { createJsonRequest } from '../api/createJsonRequest'
import { requestJson } from '../api/requestJson'
import type { UserRepository } from './userRepository'

// UserRepository の中身。サーバーの API と通信する
export const apiUserRepository: UserRepository = {
  async createUser(email, password) {
    await requestJson(
      '/api/users',
      createJsonRequest('POST', { email, password }),
      'ユーザーの登録に失敗しました',
    )
  },

  async changePassword(currentPassword, newPassword) {
    await requestJson(
      '/api/users/me/password',
      createJsonRequest('PUT', { currentPassword, newPassword }),
      'パスワードの変更に失敗しました',
    )
  },
}
