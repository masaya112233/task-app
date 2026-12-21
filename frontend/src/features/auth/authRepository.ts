import { apiAuthRepository } from './apiAuthRepository'

// ユーザーの役割（バックエンドの Role と同じ値）
export type Role = 'ADMIN' | 'USER'

// ログインしたユーザーの情報
export type User = {
  id: number
  email: string
  role: Role
}

// 認証の窓口（どんな関数があるかの約束）。
// 画面はこの約束だけを使い、中身（API版など）が何かは気にしない
export interface AuthRepository {
  // ログインする。成功したらユーザー情報を返し、失敗したらエラーを投げる
  login(email: string, password: string): Promise<User>
  // ログイン中のユーザーを返す。ログインしていなければ null。通信の失敗などはエラーを投げる
  me(): Promise<User | null>
  // ログアウトする（サーバーに Cookie とリフレッシュトークンを消してもらう）。通信の失敗などはエラーを投げる
  logout(): Promise<void>
}

// アプリで実際に使う中身。差し替えるときはここだけを変える
export const authRepository: AuthRepository = apiAuthRepository
