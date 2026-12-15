import { http, HttpResponse } from 'msw'
import type { Task } from '../features/tasks/task'

// ログインAPIに送るデータの形
type LoginRequest = {
  email: string
  password: string
}

// 偽のサーバーが持っているタスクの一覧（新しいものが先頭）。
// ブラウザのメモリの中にあるだけなので、ページを再読み込みすると最初の3件に戻る
const tasks: Task[] = [
  { id: '1', title: '企画書のドラフトを書く', done: false },
  { id: '2', title: '牛乳と卵を買う', done: false },
  { id: '3', title: 'メールの返信', done: true },
]

// 追加APIに送られてきたデータから、タスク名を取り出す（正しい形でなければ null）
function getTitle(value: unknown): string | null {
  if (
    typeof value === 'object' &&
    value !== null &&
    'title' in value &&
    typeof value.title === 'string'
  ) {
    return value.title
  }
  return null
}

// 偽のAPIの一覧（ここに書いたURLへの通信だけをMSWが受け止める）
export const handlers = [
  // POST /api/login を受け止める
  http.post('/api/login', async ({ request }) => {
    const { email, password } = (await request.json()) as LoginRequest

    // 決まった組み合わせのときだけ成功（200）
    if (email === 'test@example.com' && password === 'password') {
      return HttpResponse.json({ id: 'user-1', email })
    }

    // それ以外は失敗（401＝認証エラー）
    return HttpResponse.json(
      { message: 'メールアドレスまたはパスワードが違います' },
      { status: 401 },
    )
  }),

  // GET /api/tasks：タスクの一覧を返す
  http.get('/api/tasks', () => {
    return HttpResponse.json(tasks)
  }),

  // POST /api/tasks：タスクを追加して、追加したタスクを返す
  http.post('/api/tasks', async ({ request }) => {
    const body: unknown = await request.json().catch(() => null)
    const title = getTitle(body)?.trim() ?? ''

    // タスク名が空なら追加しない（400＝送られてきたデータが正しくない）
    if (title === '') {
      return HttpResponse.json(
        { message: 'タスク名を入力してください' },
        { status: 400 },
      )
    }

    const created: Task = { id: crypto.randomUUID(), title, done: false }
    // 先頭に入れる
    tasks.unshift(created)
    // 201＝新しく作成できた
    return HttpResponse.json(created, { status: 201 })
  }),
]