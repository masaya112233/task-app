import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { userRepository } from './userRepository'

// パスワードの最小の文字数（バックエンドの ChangePasswordRequest と同じ値）
const MIN_PASSWORD_LENGTH = 8

// キーボード操作でフォーカスが当たったときに出す輪
const focusRing =
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent'

// 送信する前に入力内容を調べる。問題があればメッセージを、なければ null を返す
function validate(
  currentPassword: string,
  newPassword: string,
  confirmPassword: string,
): string | null {
  if (currentPassword.trim() === '') {
    return '現在のパスワードを入力してください'
  }
  if (newPassword.trim() === '') {
    return '新しいパスワードを入力してください'
  }
  if (newPassword.length < MIN_PASSWORD_LENGTH) {
    return `新しいパスワードは${MIN_PASSWORD_LENGTH}文字以上で入力してください`
  }
  if (newPassword !== confirmPassword) {
    return '新しいパスワードと確認用のパスワードが一致しません'
  }
  return null
}

// パスワード変更画面。成功しても同じ画面に残り、ログインしたままになる
export function ChangePasswordPage() {
  // 3つの入力欄の値
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  // 画面に出すエラーメッセージ（エラーがないときは null）
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  // 変更に成功したかどうか（true の間「変更しました」と表示する）
  const [isChanged, setIsChanged] = useState(false)
  // 通信中かどうか（true の間はボタンを押せなくする）
  const [isSubmitting, setIsSubmitting] = useState(false)

  const handleSubmit = async (e: SubmitEvent<HTMLFormElement>) => {
    // ブラウザ標準の送信（ページの再読み込み）を止める
    e.preventDefault()
    if (isSubmitting) {
      return
    }

    // 前回のメッセージを消してから調べ直す
    setIsChanged(false)
    const validationError = validate(currentPassword, newPassword, confirmPassword)
    setErrorMessage(validationError)
    if (validationError !== null) {
      return
    }

    setIsSubmitting(true)
    try {
      await userRepository.changePassword(currentPassword, newPassword)
      // 成功したら、パスワードを画面に残さないように入力欄を空にする
      setCurrentPassword('')
      setNewPassword('')
      setConfirmPassword('')
      setIsChanged(true)
    } catch (error) {
      setErrorMessage(error instanceof Error ? error.message : 'パスワードの変更に失敗しました')
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <main className="mx-auto max-w-sm px-5 py-6 max-md:px-[14px] max-md:py-3">
      <form
        onSubmit={handleSubmit}
        className="border-line flex flex-col gap-4 rounded-xl border p-6 max-md:p-4"
      >
        <h1 className="text-[22px] font-bold">パスワードを変更</h1>

        {/* role="alert"：エラーが出たことを、画面読み上げソフトにすぐ伝える */}
        {errorMessage && (
          <p role="alert" className="text-error rounded border px-3 py-2 text-sm">
            ⚠ {errorMessage}
          </p>
        )}

        {/* role="status"：急ぎではないお知らせとして、画面読み上げソフトに伝える */}
        {isChanged && (
          <p role="status" className="border-line rounded border px-3 py-2 text-sm">
            ✓ パスワードを変更しました
          </p>
        )}

        {/* autoComplete：ブラウザのパスワード管理機能に、今のパスワードか新しいパスワードかを伝える */}
        <PasswordField
          id="current-password"
          label="現在のパスワード"
          autoComplete="current-password"
          value={currentPassword}
          onChange={setCurrentPassword}
        />
        <PasswordField
          id="new-password"
          label="新しいパスワード（8文字以上）"
          autoComplete="new-password"
          value={newPassword}
          onChange={setNewPassword}
        />
        <PasswordField
          id="confirm-password"
          label="新しいパスワード（確認）"
          autoComplete="new-password"
          value={confirmPassword}
          onChange={setConfirmPassword}
        />

        <button
          type="submit"
          disabled={isSubmitting}
          className={`border-text-main rounded border px-3 py-2 font-bold disabled:cursor-not-allowed disabled:opacity-50 ${focusRing}`}
        >
          {isSubmitting ? '変更中…' : '変更する'}
        </button>
      </form>
    </main>
  )
}

type PasswordFieldProps = {
  id: string
  label: string
  autoComplete: 'current-password' | 'new-password'
  value: string
  // 入力されたときに、新しい値を渡して呼ぶ関数
  onChange: (value: string) => void
}

// ラベル付きのパスワード入力欄（同じ形を3回書かないように部品にしている）
function PasswordField({ id, label, autoComplete, value, onChange }: PasswordFieldProps) {
  return (
    <div className="flex flex-col gap-1">
      <label htmlFor={id} className="text-sm">
        {label}
      </label>
      <input
        id={id}
        type="password"
        autoComplete={autoComplete}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        className={`border-line rounded border px-3 py-2 ${focusRing}`}
      />
    </div>
  )
}
