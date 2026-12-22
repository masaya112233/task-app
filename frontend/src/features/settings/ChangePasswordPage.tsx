import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { FormField } from './FormField'
import { MIN_PASSWORD_LENGTH, userRepository } from './userRepository'

const focusRingClass =
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent'

// 入力内容を調べ、問題があればエラーメッセージを返す（なければ null）
function validatePasswordChange(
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
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [isChanged, setIsChanged] = useState(false)
  const [isSubmitting, setIsSubmitting] = useState(false)

  // 入力内容を調べてから、パスワードを変更する
  const submitPasswordChange = async (event: SubmitEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (isSubmitting) {
      return
    }

    setIsChanged(false)
    const validationError = validatePasswordChange(currentPassword, newPassword, confirmPassword)
    setErrorMessage(validationError)
    if (validationError !== null) {
      return
    }

    setIsSubmitting(true)
    try {
      await userRepository.changePassword(currentPassword, newPassword)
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
        onSubmit={submitPasswordChange}
        className="border-line flex flex-col gap-4 rounded-xl border p-6 max-md:p-4"
      >
        <h1 className="text-[22px] font-bold">パスワードを変更</h1>

        {errorMessage && (
          <p role="alert" className="text-error rounded border px-3 py-2 text-sm">
            ⚠ {errorMessage}
          </p>
        )}

        {isChanged && (
          <p role="status" className="border-line rounded border px-3 py-2 text-sm">
            ✓ パスワードを変更しました
          </p>
        )}

        <FormField
          id="current-password"
          label="現在のパスワード"
          type="password"
          autoComplete="current-password"
          value={currentPassword}
          onChange={setCurrentPassword}
        />
        <FormField
          id="new-password"
          label={`新しいパスワード（${MIN_PASSWORD_LENGTH}文字以上）`}
          type="password"
          autoComplete="new-password"
          value={newPassword}
          onChange={setNewPassword}
        />
        <FormField
          id="confirm-password"
          label="新しいパスワード（確認）"
          type="password"
          autoComplete="new-password"
          value={confirmPassword}
          onChange={setConfirmPassword}
        />

        <button
          type="submit"
          disabled={isSubmitting}
          className={`border-text-main rounded border px-3 py-2 font-bold disabled:cursor-not-allowed disabled:opacity-50 ${focusRingClass}`}
        >
          {isSubmitting ? '変更中…' : '変更する'}
        </button>
      </form>
    </main>
  )
}
