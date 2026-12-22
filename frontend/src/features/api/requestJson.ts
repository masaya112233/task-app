import { fetchWithTokenRefresh } from './fetchWithTokenRefresh'
import { getErrorMessage } from './getErrorMessage'

// サーバーと通信し、返ってきた JSON を返す（中身がなければ null）。
// 失敗したら、画面に出せるメッセージを入れた Error を投げる
export async function requestJson(
  url: string,
  init: RequestInit,
  fallbackMessage: string,
): Promise<unknown> {
  let response: Response
  try {
    response = await fetchWithTokenRefresh(url, init)
  } catch {
    throw new Error('サーバーに接続できませんでした')
  }

  const data: unknown = await response.json().catch(() => null)
  if (!response.ok) {
    throw new Error(getErrorMessage(data) ?? fallbackMessage)
  }
  return data
}
