import { beforeEach, describe, expect, it, vi } from 'vitest'
import { requestJson } from '../api/requestJson'
import { apiUserRepository } from './apiUserRepository'

vi.mock('../api/requestJson')

describe('apiUserRepository', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('ユーザー登録は、メールアドレスとパスワードを送る', async () => {
    await apiUserRepository.createUser('taro@example.com', 'password123')

    expect(requestJson).toHaveBeenCalledWith(
      '/api/users',
      {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email: 'taro@example.com', password: 'password123' }),
      },
      'ユーザーの登録に失敗しました',
    )
  })

  it('パスワード変更は、現在と新しいパスワードを送る', async () => {
    await apiUserRepository.changePassword('oldpassword', 'newpassword')

    expect(requestJson).toHaveBeenCalledWith(
      '/api/users/me/password',
      {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ currentPassword: 'oldpassword', newPassword: 'newpassword' }),
      },
      'パスワードの変更に失敗しました',
    )
  })

  it('通信に失敗したら、その例外がそのまま伝わる', async () => {
    vi.mocked(requestJson).mockRejectedValue(new Error('サーバーに接続できませんでした'))

    await expect(apiUserRepository.createUser('a', 'b')).rejects.toThrow(
      'サーバーに接続できませんでした',
    )
    await expect(apiUserRepository.changePassword('a', 'b')).rejects.toThrow(
      'サーバーに接続できませんでした',
    )
  })
})
