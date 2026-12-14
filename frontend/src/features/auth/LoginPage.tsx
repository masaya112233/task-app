import { useState } from 'react'
import type { SubmitEvent } from 'react'

// ログイン画面（入力値の保持と送信時の動作確認のみ。実際の認証処理はまだない）
export function LoginPage() {
  // 入力欄の値を覚えておく state（画面に表示する値と同じものを持つ）
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')

  // フォーム送信時の処理（今は動作確認のため入力値をコンソールに出すだけ）
  const handleSubmit = (e: SubmitEvent<HTMLFormElement>) => {
    // ブラウザ標準の送信（ページの再読み込み）を止める
    e.preventDefault()
    console.log('ログイン送信', { email, password })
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

        <button type="submit" className="rounded border px-3 py-2 font-bold">
          ログイン
        </button>

        {/* 新規登録画面へのリンク（見た目のみ）。href を付けていないため、クリックしても移動しない。
            登録画面とルーティングを作ったら、React Router の Link に置き換える */}
        <p className="text-center text-sm">
          <a className="underline">新規登録の場合はこちら</a>
        </p>
      </form>
    </main>
  )
}
