import { apiAuthRepository } from './apiAuthRepository'

export type Role = 'ADMIN' | 'USER'

export type User = {
  id: number
  email: string
  role: Role
}

// ログインに関する通信。どの関数も、失敗したらエラーを投げる
export interface AuthRepository {
  // ログインし、ログインしたユーザーを返す
  login(email: string, password: string): Promise<User>
  // ログイン中のユーザーを取得する（ログインしていなければ null）
  fetchCurrentUser(): Promise<User | null>
  // ログアウトする
  logout(): Promise<void>
}

export const authRepository: AuthRepository = apiAuthRepository
