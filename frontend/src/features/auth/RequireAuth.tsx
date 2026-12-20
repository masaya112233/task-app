import { Navigate, Outlet } from 'react-router'
import { useAuth } from './authContext'

// ログインしている人だけが、中の画面を見られるようにする関所。
// App.tsx で、ログインが必要な画面をこの中に入れる
export function RequireAuth() {
  const { user, isLoading } = useAuth()

  // ログイン状態の確認中は、判断せずに待つ
  if (isLoading) {
    return <p className="text-text-sub p-4 text-sm">読み込み中…</p>
  }
  // 未ログインならログイン画面へ（replace：ブラウザの「戻る」でここに戻らないようにする）
  if (user === null) {
    return <Navigate to="/login" replace />
  }
  // ログイン中なら、中の画面（Outlet）を表示する
  return <Outlet />
}