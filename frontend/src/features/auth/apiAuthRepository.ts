import type { AuthRepository, User } from './authRepository'

// サーバーから返ってきた値が User の形になっているか確かめる
function isUser(value: unknown): value is User {
  return (
    typeof value === 'object' &&
    value !== null &&
    'id' in value &&
    typeof value.id === 'string' &&
    'email' in value &&
    typeof value.email === 'string'
  )
}

// サーバーから返ってきたエラーの値からメッセージを取り出す（なければ null）
function getErrorMessage(value: unknown): string | null {
  if (
    typeof value === 'object' &&
    value !== null &&
    'message' in value &&
    typeof value.message === 'string'
  ) {
    return value.message
  }
  return null
}

// 認証の窓口の API 版（/api/... にリクエストを送る）
export const apiAuthRepository: AuthRepository = {
  async login(email, password) {
    let res: Response
    try {
      res = await fetch('/api/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password }),
      })
    } catch {
      // サーバーにつながらないなど、通信そのものが失敗したとき
      throw new Error('サーバーに接続できませんでした')
    }

    // 中身が JSON でない場合（サーバーの不具合など）は null として扱う
    const data: unknown = await res.json().catch(() => null)

    // res.ok は HTTP ステータスが 200番台（成功）のとき true
    if (!res.ok) {
      throw new Error(getErrorMessage(data) ?? 'ログインに失敗しました')
    }
    if (!isUser(data)) {
      throw new Error('サーバーから予期しない応答がありました')
    }
    return data
  },
}
