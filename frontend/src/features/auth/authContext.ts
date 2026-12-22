import { createContext, useContext } from 'react'
import type { User } from './authRepository'

export type AuthContextValue = {
  user: User | null
  // 起動時に、ログイン中かどうかをサーバーに確認している間は true
  isLoading: boolean
  // ログインする。失敗したらエラーを投げる
  login: (email: string, password: string) => Promise<void>
  // ログアウトする。通信に失敗しても画面上は必ずログアウトし、エラーは投げない
  logout: () => Promise<void>
}

export const AuthContext = createContext<AuthContextValue | null>(null)

// ログイン状態と、ログイン・ログアウトの関数を受け取るカスタムフック
export function useAuth(): AuthContextValue {
  const authContextValue = useContext(AuthContext)
  if (authContextValue === null) {
    throw new Error('useAuth は AuthProvider の中で使ってください')
  }
  return authContextValue
}
