import { apiUserRepository } from './apiUserRepository'

// バックエンドの入力チェックと同じ値にする
export const MIN_PASSWORD_LENGTH = 8

// ユーザーのデータの読み書き。どの関数も、失敗したらエラーを投げる
export interface UserRepository {
  // 一般ユーザーを登録する（管理者だけができる）
  createUser(email: string, password: string): Promise<void>
  // 自分のパスワードを変更する
  changePassword(currentPassword: string, newPassword: string): Promise<void>
}

export const userRepository: UserRepository = apiUserRepository
