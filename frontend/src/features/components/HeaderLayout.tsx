import { Outlet } from 'react-router'
import { Header } from './Header'

// ヘッダー付きの画面の共通の枠。
// App.tsx でこの枠の中に入れた画面（今はタスク画面だけ）に、ヘッダーが表示される
export function HeaderLayout() {
  return (
    // 画面全体：薄いグレーの背景で、少なくとも画面の高さいっぱいに広げる
    <div className="bg-page text-text-main min-h-screen">
      <Header />
      {/* Outlet：今のURLに対応する画面（例：/tasks ならタスク画面）がここに入る */}
      <Outlet />
    </div>
  )
}
