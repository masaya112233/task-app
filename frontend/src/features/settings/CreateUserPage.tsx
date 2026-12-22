import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { FormField } from './FormField'
import { MIN_PASSWORD_LENGTH, userRepository } from './userRepository'

// 入力内容を調べ、問題があればエラーメッセージを返す（なければ null）。
// メールアドレスの形式や重複は、サーバーが調べる
function validateNewUser(email: string, password: string, confirmPassword: string): string | null {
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

// ユーザー登録画面（管理者だけが開ける）。成功しても同じ画面に残り、続けて次の人を登録できる
export function CreateUserPage() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [createdEmail, setCreatedEmail] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)

  // 入力内容を調べてから、ユーザーを登録する
  const submitNewUser = async (event: SubmitEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (isSubmitting) {
      return
    }

    setCreatedEmail(null)
    const validationError = validateNewUser(email, password, confirmPassword)
    setErrorMessage(validationError)
    if (validationError !== null) {
      return
    }

    setIsSubmitting(true)
    try {
      await userRepository.createUser(email, password)
      setCreatedEmail(email)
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
      <form
        onSubmit={submitNewUser}
        noValidate
        className="border-line flex flex-col gap-4 rounded-xl border p-6 max-md:p-4"
      >
        <h1 className="text-[22px] font-bold">ユーザーを追加</h1>
        <p className="text-text-sub text-sm">
          登録した人に初期パスワードを伝え、ログイン後に変更してもらってください。
        </p>

        {errorMessage && (
          <p role="alert" className="text-error rounded border px-3 py-2 text-sm">
            ⚠ {errorMessage}
          </p>
        )}

        {createdEmail && (
          <p role="status" className="border-line rounded border px-3 py-2 text-sm break-all">
            ✓ {createdEmail} を登録しました
          </p>
        )}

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
