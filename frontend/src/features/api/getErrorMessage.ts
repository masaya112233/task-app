// サーバーのエラーの応答（{ message: "..." }）からメッセージを取り出す（なければ null）
export function getErrorMessage(value: unknown): string | null {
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
