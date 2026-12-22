import { apiUserRepository } from './apiUserRepository'

// パスワードの最小の文字数（バックエンドの入力チェックと同じ値）
export const MIN_PASSWORD_LENGTH = 8

// ユーザー情報の読み書きの窓口（どんな関数があるかの約束）。
// 画面はこの約束だけを使い、中身（API版など）が何かは気にしない
export interface UserRepository {
  // 一般ユーザーを登録する（管理者だけができる）。失敗したらエラーを投げる
  createUser(email: string, password: string): Promise<void>
  // 自分のパスワードを変更する。失敗したらエラーを投げる
  changePassword(currentPassword: string, newPassword: string): Promise<void>
}

// アプリで実際に使う中身。差し替えるときはここだけを変える
export const userRepository: UserRepository = apiUserRepository
