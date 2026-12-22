// catch で受け取ったエラーを、画面に出すメッセージに変える
export function toDisplayMessage(error: unknown, fallbackMessage: string): string {
  return error instanceof Error ? error.message : fallbackMessage
}
