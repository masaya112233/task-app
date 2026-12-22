import { requestJson } from '../api/requestJson'
import type { UserRepository } from './userRepository'

// ユーザー情報の窓口の API 版（/api/users にリクエストを送る）
export const apiUserRepository: UserRepository = {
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
