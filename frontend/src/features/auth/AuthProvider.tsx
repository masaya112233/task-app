import { useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { setSessionExpiredHandler } from '../api/fetchWithTokenRefresh'
import { AuthContext } from './authContext'
import { authRepository } from './authRepository'
import type { User } from './authRepository'

type AuthProviderProps = {
  children: ReactNode
}

// ログイン状態を管理し、中に入れた画面すべてに渡す
export function AuthProvider({ children }: AuthProviderProps) {
  const [user, setUser] = useState<User | null>(null)
  // 確認が終わる前に「未ログイン」と判断してログイン画面へ移動しないように、true から始める
  const [isLoading, setIsLoading] = useState(true)

  // 使っている途中でログインが切れたら、未ログインにする
  useEffect(() => {
    setSessionExpiredHandler(() => setUser(null))
    return () => {
      setSessionExpiredHandler(null)
    }
  }, [])

  useEffect(() => {
    let isCancelled = false

    // ログイン中のユーザーを読み込む。確認に失敗したら未ログインとして扱う
    const loadCurrentUser = async () => {
      try {
        const currentUser = await authRepository.fetchCurrentUser()
        if (!isCancelled) {
          setUser(currentUser)
        }
      } catch {
        if (!isCancelled) {
          setUser(null)
        }
      } finally {
        if (!isCancelled) {
          setIsLoading(false)
        }
      }
    }

    void loadCurrentUser()
    return () => {
      isCancelled = true
    }
  }, [])

  // ログインし、ログインしたユーザーを覚える
  const login = async (email: string, password: string) => {
    const loggedInUser = await authRepository.login(email, password)
    setUser(loggedInUser)
  }

  // ログアウトする
  const logout = async () => {
    try {
      await authRepository.logout()
    } catch {
      // 通信に失敗しても、画面上はログアウトさせる
    }
    setUser(null)
  }

  return <AuthContext value={{ user, isLoading, login, logout }}>{children}</AuthContext>
}
