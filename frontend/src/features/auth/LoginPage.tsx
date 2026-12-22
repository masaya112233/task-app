import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { Navigate } from 'react-router'
import { toDisplayMessage } from '../api/toDisplayMessage'
import { ErrorMessage } from '../components/ErrorMessage'
import { useAuth } from './authContext'

// ログイン画面。ログインに成功したら、タスク画面へ移動する
export function LoginPage() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const { user, login } = useAuth()

  // 入力したメールアドレスとパスワードでログインする
  const submitLogin = async (event: SubmitEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (isSubmitting) {
      return
    }
    setIsSubmitting(true)
    setErrorMessage(null)

    try {
      await login(email, password)
    } catch (error) {
      setErrorMessage(toDisplayMessage(error, 'ログインに失敗しました'))
    } finally {
      setIsSubmitting(false)
    }
  }

  if (user !== null) {
    return <Navigate to="/tasks" replace />
  }

  return (
    <main className="flex min-h-screen items-center justify-center p-4">
      <form
        onSubmit={submitLogin}
        className="flex w-full max-w-sm flex-col gap-4 rounded-lg border p-6"
      >
        <h1 className="text-center text-2xl font-bold">ログイン</h1>

        <ErrorMessage message={errorMessage} className="rounded border px-3 py-2 text-sm" />

        <div className="flex flex-col gap-1">
          <label htmlFor="email">メールアドレス</label>
          <input
            id="email"
            type="email"
            autoComplete="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            className="rounded border px-3 py-2"
          />
        </div>

        <div className="flex flex-col gap-1">
          <label htmlFor="password">パスワード</label>
          <input
            id="password"
            type="password"
            autoComplete="current-password"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            className="rounded border px-3 py-2"
          />
        </div>

        <button
          type="submit"
          disabled={isSubmitting}
          className="rounded border px-3 py-2 font-bold disabled:cursor-not-allowed disabled:opacity-50"
        >
          {isSubmitting ? 'ログイン中…' : 'ログイン'}
        </button>
      </form>
    </main>
  )
}
