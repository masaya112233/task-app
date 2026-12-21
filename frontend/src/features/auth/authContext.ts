import { createContext, useContext } from 'react'
import type { User } from './authRepository'

// Context で配る中身の形
export type AuthContextValue = {
  // ログイン中のユーザー（ログインしていなければ null）
  user: User | null
  // 起動時のログイン状態の確認（/api/auth/me）が終わっていないあいだ true
  isLoading: boolean
  // ログインする。失敗したらエラーを投げる
  login: (email: string, password: string) => Promise<void>
  // ログアウトする。サーバーへの通知が失敗しても、画面上は必ずログアウトする（エラーは投げない）
  logout: () => Promise<void>
}

// ログイン状態を入れる Context。AuthProvider の外では null になる
export const AuthContext = createContext<AuthContextValue | null>(null)

// 画面からログイン状態を使うためのフック
export function useAuth(): AuthContextValue {
  const value = useContext(AuthContext)
  // AuthProvider で包み忘れたときに、すぐ気づけるようにする
  if (value === null) {
    throw new Error('useAuth は AuthProvider の中で使ってください')
  }
  return value
}