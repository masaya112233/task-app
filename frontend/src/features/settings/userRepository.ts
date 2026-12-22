import { apiUserRepository } from './apiUserRepository'

// ユーザー情報の読み書きの窓口（どんな関数があるかの約束）。
// 画面はこの約束だけを使い、中身（API版など）が何かは気にしない
export interface UserRepository {
  // 自分のパスワードを変更する。失敗したらエラーを投げる
  changePassword(currentPassword: string, newPassword: string): Promise<void>
}

// アプリで実際に使う中身。差し替えるときはここだけを変える
export const userRepository: UserRepository = apiUserRepository
