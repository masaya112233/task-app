import { requestJson } from '../api/requestJson'
import type { UserRepository } from './userRepository'

// ユーザー情報の窓口の API 版（/api/users にリクエストを送る）
export const apiUserRepository: UserRepository = {
  async createUser(email, password) {
    // 登録されたユーザーの情報も返ってくるが、画面では使わないので受け取らない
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
    // 成功すると 204（返す中身なし）が返るので、返ってきた値は使わない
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
