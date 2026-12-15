import { Outlet } from 'react-router'
import { Header } from './Header'

// レイアウト確認用の仮のメールアドレス（ログイン状態の共有を作ったら、ログイン中のユーザーに置き換える）
const sampleEmail = 'user@example.com'

// ヘッダー付きの画面の共通の枠。
// App.tsx でこの枠の中に入れた画面（今はタスク画面だけ）に、ヘッダーが表示される
export function HeaderLayout() {
  return (
    // 画面全体：白い背景で、少なくとも画面の高さいっぱいに広げる
    <div className="bg-surface text-text-main min-h-screen">
      <Header email={sampleEmail} />
      {/* Outlet：今のURLに対応する画面（例：/tasks ならタスク画面）がここに入る */}
      <Outlet />
    </div>
  )
}
