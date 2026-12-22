import { Outlet } from 'react-router'
import { useAuth } from '../auth/authContext'
import { Header } from './Header'

// ヘッダーと、今の URL に対応する画面を並べて表示する
export function HeaderLayout() {
  const { user } = useAuth()
  if (user === null) {
    return null
  }
  return (
    <div className="bg-surface text-text-main min-h-screen">
      <Header email={user.email} />
      <Outlet />
    </div>
  )
}
