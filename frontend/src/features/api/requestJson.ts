import { fetchWithTokenRefresh } from './fetchWithTokenRefresh'
import { readJson, receiveResponse } from './serverResponse'

// サーバーと通信し、返ってきた JSON を返す（中身がなければ null）。
// 失敗したら、画面に出せるメッセージを入れた Error を投げる
export async function requestJson(
  url: string,
  init: RequestInit,
  fallbackMessage: string,
): Promise<unknown> {
  const response = await receiveResponse(() => fetchWithTokenRefresh(url, init))
  return readJson(response, fallbackMessage)
}
