import { getErrorMessage } from './getErrorMessage'

// 通信を行い、サーバーの応答を返す。つながらなければ、そのことを伝える Error を投げる
export async function receiveResponse(send: () => Promise<Response>): Promise<Response> {
  try {
    return await send()
  } catch {
    throw new Error('サーバーに接続できませんでした')
  }
}

// 応答の JSON を取り出す（中身がなければ null）。
// エラーの応答なら、サーバーのメッセージ（なければ fallbackMessage）を入れた Error を投げる
export async function readJson(response: Response, fallbackMessage: string): Promise<unknown> {
  const data: unknown = await response.json().catch(() => null)
  if (!response.ok) {
    throw new Error(getErrorMessage(data) ?? fallbackMessage)
  }
  return data
}

// データが期待した形なら、その型の値として返す。違えば Error を投げる
export function ensureExpectedData<T>(
  data: unknown,
  isExpected: (value: unknown) => value is T,
): T {
  if (!isExpected(data)) {
    throw new Error('サーバーから予期しない応答がありました')
  }
  return data
}
