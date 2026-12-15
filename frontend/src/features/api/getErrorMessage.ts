// サーバーから返ってきたエラーの値（{ message: "..." } の形）からメッセージを取り出す（なければ null）。
// 認証・タスクなど、どの API 版の Repository からも使う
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
