import { Navigate, Outlet } from 'react-router'
import { useAuth } from './authContext'

// 管理者にだけ中の画面を表示し、それ以外の人はタスク画面へ移動させる。
// これは表示の切り替えだけで、本当の制限はバックエンドが行う（管理者以外が API を呼ぶと 403）
export function RequireAdmin() {
  const { user } = useAuth()

  if (user?.role !== 'ADMIN') {
    return <Navigate to="/tasks" replace />
  }
  return <Outlet />
}
