import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { Navigate } from 'react-router'
import { useAuth } from './authContext'

// ログイン画面（AuthRepository でログインし、成功したらタスク画面へ移動、失敗時はエラーを表示する）
export function LoginPage() {
  // 入力欄の値を覚えておく state（画面に表示する値と同じものを持つ）
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  // 画面に出すエラーメッセージ（エラーがないときは null）
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  // 通信中かどうか（true の間はログインボタンを押せなくする）
  const [isSubmitting, setIsSubmitting] = useState(false)
  // ログイン中のユーザーと、ログインする関数（AuthProvider から受け取る）
  const { user, login } = useAuth()

  const handleSubmit = async (e: SubmitEvent<HTMLFormElement>) => {
    // ブラウザ標準の送信（ページの再読み込み）を止める
    e.preventDefault()
    // 通信中なら何もしない（Enter キーでの送信も止めるため）
    if (isSubmitting) {
      return
    }
    setIsSubmitting(true)
    // 前回のエラーメッセージを消してから送信する
    setErrorMessage(null)

    try {
      // ログインに成功すると user が入り、下の Navigate でタスク画面へ移動する
      await login(email, password)
    } catch (error) {
      // 失敗の理由は AuthRepository が Error のメッセージに入れている
      setErrorMessage(
        error instanceof Error ? error.message : 'ログインに失敗しました',
      )
    } finally {
      // 成功・失敗のどちらでも、通信が終わったらボタンを押せる状態に戻す
      setIsSubmitting(false)
    }
  }

  // ログイン済みならタスク画面へ（ログイン直後と、ログイン済みで /login を開いたときの両方）
  if (user !== null) {
    return <Navigate to="/tasks" replace />
  }

  return (
    // 画面全体を使い、中身を縦横の中央に配置する
    <main className="flex min-h-screen items-center justify-center p-4">
      {/* カード：枠線と内側の余白で囲む。横幅はスマホでは画面いっぱい、PCでは最大 sm(24rem) まで */}
      <form
        onSubmit={handleSubmit}
        className="flex w-full max-w-sm flex-col gap-4 rounded-lg border p-6"
      >
        <h1 className="text-center text-2xl font-bold">ログイン</h1>

        {/* エラーメッセージ（エラーがあるときだけ表示）。
            role="alert" で、画面読み上げソフトにもエラーが出たことを伝える。
            text-error は index.css で定義したエラー用の色（赤）。枠線も文字と同じ色になる */}
        {errorMessage && (
          <p role="alert" className="text-error rounded border px-3 py-2 text-sm">
            ⚠ {errorMessage}
          </p>
        )}

        {/* ラベルを入力欄の上に置くため、縦並び（flex-col）にする */}
        <div className="flex flex-col gap-1">
          <label htmlFor="email">メールアドレス</label>
          <input
            id="email"
            type="email"
            autoComplete="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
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
            onChange={(e) => setPassword(e.target.value)}
            className="rounded border px-3 py-2"
          />
        </div>

        {/* 通信中は disabled（押せない状態）にし、半透明にして押せないことを見た目でも伝える */}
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
