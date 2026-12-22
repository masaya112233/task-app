import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { FormField } from './FormField'
import { MIN_PASSWORD_LENGTH, userRepository } from './userRepository'

// 送信する前に入力内容を調べる。問題があればメッセージを、なければ null を返す。
// メールアドレスの形式や重複は、サーバーが調べてメッセージを返す
function validate(email: string, password: string, confirmPassword: string): string | null {
  if (email.trim() === '') {
    return 'メールアドレスを入力してください'
  }
  if (password.trim() === '') {
    return '初期パスワードを入力してください'
  }
  if (password.length < MIN_PASSWORD_LENGTH) {
    return `初期パスワードは${MIN_PASSWORD_LENGTH}文字以上で入力してください`
  }
  if (password !== confirmPassword) {
    return '初期パスワードと確認用のパスワードが一致しません'
  }
  return null
}

// ユーザー登録画面（管理者だけが開ける）。登録されるのは一般ユーザーだけ。
// 成功しても同じ画面に残るので、続けて次の人を登録できる
export function CreateUserPage() {
  // 3つの入力欄の値
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  // 画面に出すエラーメッセージ（エラーがないときは null）
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  // 登録に成功したメールアドレス（成功のメッセージに出す。まだ登録していなければ null）
  const [createdEmail, setCreatedEmail] = useState<string | null>(null)
  // 通信中かどうか（true の間はボタンを押せなくする）
  const [isSubmitting, setIsSubmitting] = useState(false)

  const handleSubmit = async (e: SubmitEvent<HTMLFormElement>) => {
    // ブラウザ標準の送信（ページの再読み込み）を止める
    e.preventDefault()
    if (isSubmitting) {
      return
    }

    // 前回のメッセージを消してから調べ直す
    setCreatedEmail(null)
    const validationError = validate(email, password, confirmPassword)
    setErrorMessage(validationError)
    if (validationError !== null) {
      return
    }

    setIsSubmitting(true)
    try {
      await userRepository.createUser(email, password)
      setCreatedEmail(email)
      // 次の人をすぐ登録できるように、入力欄を空にする
      setEmail('')
      setPassword('')
      setConfirmPassword('')
    } catch (error) {
      setErrorMessage(error instanceof Error ? error.message : 'ユーザーの登録に失敗しました')
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <main className="mx-auto max-w-sm px-5 py-6 max-md:px-[14px] max-md:py-3">
      {/* noValidate：ブラウザ標準の入力チェックの吹き出しを止めて、メッセージの出し方をこの画面でそろえる */}
      <form
        onSubmit={handleSubmit}
        noValidate
        className="border-line flex flex-col gap-4 rounded-xl border p-6 max-md:p-4"
      >
        <h1 className="text-[22px] font-bold">ユーザーを追加</h1>
        <p className="text-text-sub text-sm">
          登録した人に初期パスワードを伝え、ログイン後に変更してもらってください。
        </p>

        {/* role="alert"：エラーが出たことを、画面読み上げソフトにすぐ伝える */}
        {errorMessage && (
          <p role="alert" className="text-error rounded border px-3 py-2 text-sm">
            ⚠ {errorMessage}
          </p>
        )}

        {/* role="status"：急ぎではないお知らせとして、画面読み上げソフトに伝える。
            break-all：長いメールアドレスを途中で折り返す */}
        {createdEmail && (
          <p role="status" className="border-line rounded border px-3 py-2 text-sm break-all">
            ✓ {createdEmail} を登録しました
          </p>
        )}

        {/* autoComplete="off"：管理者自身のメールアドレスが自動で入らないようにする */}
        <FormField
          id="new-user-email"
          label="メールアドレス"
          type="email"
          autoComplete="off"
          value={email}
          onChange={setEmail}
        />
        <FormField
          id="new-user-password"
          label={`初期パスワード（${MIN_PASSWORD_LENGTH}文字以上）`}
          type="password"
          autoComplete="new-password"
          value={password}
          onChange={setPassword}
        />
        <FormField
          id="new-user-confirm-password"
          label="初期パスワード（確認）"
          type="password"
          autoComplete="new-password"
          value={confirmPassword}
          onChange={setConfirmPassword}
        />

        <button
          type="submit"
          disabled={isSubmitting}
          className="border-text-main focus-visible:outline-accent rounded border px-3 py-2 font-bold focus-visible:outline-2 focus-visible:outline-offset-2 disabled:cursor-not-allowed disabled:opacity-50"
        >
          {isSubmitting ? '登録中…' : '登録する'}
        </button>
      </form>
    </main>
  )
}
