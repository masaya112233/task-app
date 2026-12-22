import { useState } from 'react'
import type { SubmitEvent } from 'react'
import { toDisplayMessage } from '../api/toDisplayMessage'
import { FormField } from './FormField'
import { SettingsForm } from './SettingsForm'
import { MIN_PASSWORD_LENGTH, userRepository } from './userRepository'
import { validateNewPassword } from './validateNewPassword'

// 入力内容を調べ、問題があればエラーメッセージを返す（なければ null）。
// メールアドレスの形式や重複は、サーバーが調べる
function validateNewUser(email: string, password: string, confirmPassword: string): string | null {
  if (email.trim() === '') {
    return 'メールアドレスを入力してください'
  }
  return validateNewPassword('初期パスワード', password, confirmPassword)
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
      setErrorMessage(toDisplayMessage(error, 'ユーザーの登録に失敗しました'))
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <SettingsForm
      title="ユーザーを追加"
      description="登録した人に初期パスワードを伝え、ログイン後に変更してもらってください。"
      errorMessage={errorMessage}
      successMessage={createdEmail && `${createdEmail} を登録しました`}
      isSubmitting={isSubmitting}
      submitLabel="登録する"
      submittingLabel="登録中…"
      onSubmit={submitNewUser}
    >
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
    </SettingsForm>
  )
}
