import { Navigate, Outlet } from 'react-router'
import { useAuth } from './authContext'

// ログインしている人にだけ中の画面を表示し、未ログインならログイン画面へ移動させる
export function RequireAuth() {
  const { user, isLoading } = useAuth()

  if (isLoading) {
    return <p className="text-text-sub p-4 text-sm">読み込み中…</p>
  }
  if (user === null) {
    return <Navigate to="/login" replace />
  }
  return <Outlet />
}
