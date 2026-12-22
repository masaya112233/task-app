import { Navigate, Outlet } from 'react-router'
import { useAuth } from './authContext'

// 管理者だけが見られる画面の入口。RequireAuth の内側で使う。
// 管理者でなければタスク画面へ移動させる。
// これは使いやすさのためのもので、本当の制限はバックエンドが行う（管理者以外が API を呼ぶと 403）
export function RequireAdmin() {
  const { user } = useAuth()

  if (user?.role !== 'ADMIN') {
    return <Navigate to="/tasks" replace />
  }
  return <Outlet />
}
