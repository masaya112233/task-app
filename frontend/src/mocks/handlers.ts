import { http, HttpResponse } from 'msw'

// ログインAPIに送るデータの形
type LoginRequest = {
  email: string
  password: string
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
]