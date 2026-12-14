import { apiAuthRepository } from './apiAuthRepository'

// ログインしたユーザーの情報
export type User = {
  id: string
  email: string
}

// 認証の窓口（どんな関数があるかの約束）。
// 画面はこの約束だけを使い、中身（API版など）が何かは気にしない
export interface AuthRepository {
  // ログインする。成功したらユーザー情報を返し、失敗したらエラーを投げる
  login(email: string, password: string): Promise<User>
}

// アプリで実際に使う中身。差し替えるときはここだけを変える
export const authRepository: AuthRepository = apiAuthRepository
