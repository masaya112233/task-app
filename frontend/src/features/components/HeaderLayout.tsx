import { Outlet } from 'react-router'
import { useAuth } from '../auth/authContext'
import { Header } from './Header'

// ヘッダー付きの画面の共通の枠。
// App.tsx でこの枠の中に入れた画面（タスク画面やパスワード変更画面）に、ヘッダーが表示される
export function HeaderLayout() {
  const { user } = useAuth()
  // RequireAuth の内側なので、ここではいつもログイン中のはず。
  // ただ TypeScript にはそれがわからないので、念のため null のときは何も出さない
  if (user === null) {
    return null
  }
  return (
    // 画面全体：白い背景で、少なくとも画面の高さいっぱいに広げる
    <div className="bg-surface text-text-main min-h-screen">
      <Header email={user.email} />
      {/* Outlet：今のURLに対応する画面（例：/tasks ならタスク画面）がここに入る */}
      <Outlet />
    </div>
  )
}
