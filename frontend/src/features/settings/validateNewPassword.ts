import { MIN_PASSWORD_LENGTH } from './userRepository'

// これから使うパスワードを調べ、問題があればエラーメッセージを返す（なければ null）。
// passwordLabel は、メッセージに出すパスワードの呼び名
export function validateNewPassword(
  passwordLabel: string,
  password: string,
  confirmPassword: string,
): string | null {
  if (password.trim() === '') {
    return `${passwordLabel}を入力してください`
  }
  if (password.length < MIN_PASSWORD_LENGTH) {
    return `${passwordLabel}は${MIN_PASSWORD_LENGTH}文字以上で入力してください`
  }
  if (password !== confirmPassword) {
    return `${passwordLabel}と確認用のパスワードが一致しません`
  }
  return null
}
