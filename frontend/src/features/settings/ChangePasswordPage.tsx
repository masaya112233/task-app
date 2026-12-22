import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { toDisplayMessage } from '../api/toDisplayMessage'
import { FormField } from './FormField'
import { SettingsForm } from './SettingsForm'
import { MIN_PASSWORD_LENGTH, userRepository } from './userRepository'
import { validateNewPassword } from './validateNewPassword'

// 入力内容を調べ、問題があればエラーメッセージを返す（なければ null）
function validatePasswordChange(
  currentPassword: string,
  newPassword: string,
  confirmPassword: string,
): string | null {
  if (currentPassword.trim() === '') {
    return '現在のパスワードを入力してください'
  }
  return validateNewPassword('新しいパスワード', newPassword, confirmPassword)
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
      setErrorMessage(toDisplayMessage(error, 'パスワードの変更に失敗しました'))
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <SettingsForm
      title="パスワードを変更"
      errorMessage={errorMessage}
      successMessage={isChanged ? 'パスワードを変更しました' : null}
      isSubmitting={isSubmitting}
      submitLabel="変更する"
      submittingLabel="変更中…"
      onSubmit={submitPasswordChange}
    >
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
    </SettingsForm>
  )
}
