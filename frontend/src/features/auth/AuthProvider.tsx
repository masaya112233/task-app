import { useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { AuthContext } from './authContext'
import { authRepository } from './authRepository'
import type { User } from './authRepository'
import { setUnauthorizedHandler } from '../api/apiFetch'

type AuthProviderProps = {
  // この中に入れた画面すべてが、useAuth でログイン状態を使える
  children: ReactNode
}

// ログイン状態を持ち、中の画面に配る部品
export function AuthProvider({ children }: AuthProviderProps) {
  const [user, setUser] = useState<User | null>(null)
  // 最初は「確認中」から始める（確認前に「未ログイン」と判断して /login に飛ばさないため）
  const [isLoading, setIsLoading] = useState(true)

  // ログインが切れたら（apiFetch で refresh も失敗したら）、未ログインにする。
  // user が null になると、RequireAuth がログイン画面へ移動してくれる
  useEffect(() => {
    setUnauthorizedHandler(() => setUser(null))
    // 後片付け：AuthProvider がなくなったら登録を外す
    return () => {
      setUnauthorizedHandler(null)
    }
  }, [])

  // アプリの起動時に 1 回だけ、サーバーにログイン中かどうかを聞く
  useEffect(() => {
    let ignore = false

    authRepository
      .me()
      .then((current) => {
        if (!ignore) {
          setUser(current)
        }
      })
      .catch(() => {
        // サーバーにつながらないときなどは、未ログインとして扱う
        // （ログイン画面でログインしようとしたときに、エラーメッセージが出る）
        if (!ignore) {
          setUser(null)
        }
      })
      .finally(() => {
        if (!ignore) {
          setIsLoading(false)
        }
      })

    return () => {
      ignore = true
    }
  }, [])

  // ログインする。成功したら user に保存する（失敗したらエラーがそのまま呼び出し元へ伝わる）
  const login = async (email: string, password: string) => {
    const loggedIn = await authRepository.login(email, password)
    setUser(loggedIn)
  }

  // ログアウトする。サーバーへの通知が失敗しても、最後に必ず未ログインにする。
  // user が null になると、RequireAuth がログイン画面へ移動してくれる
  const logout = async () => {
    try {
      await authRepository.logout()
    } catch {
      // サーバーにつながらないときなども、画面上はログアウトさせる
    }
    setUser(null)
  }

  return <AuthContext value={{ user, isLoading, login, logout }}>{children}</AuthContext>
}