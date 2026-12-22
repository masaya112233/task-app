import { apiFetch } from './apiFetch'
import { getErrorMessage } from './getErrorMessage'

// fetch で通信し、返ってきた JSON を返す共通の処理。
// 通信の失敗やエラーの応答のときは、画面に出せるメッセージを入れた Error を投げる
export async function requestJson(
  url: string,
  init: RequestInit,
  fallbackMessage: string,
): Promise<unknown> {
  let res: Response
  try {
    res = await apiFetch(url, init)
  } catch {
    // サーバーにつながらないなど、通信そのものが失敗したとき
    throw new Error('サーバーに接続できませんでした')
  }

  // 中身が JSON でない場合（サーバーの不具合など）は null として扱う
  const data: unknown = await res.json().catch(() => null)

  // res.ok は HTTP ステータスが 200番台（成功）のとき true
  if (!res.ok) {
    throw new Error(getErrorMessage(data) ?? fallbackMessage)
  }
  return data
}
