import { Navigate, Route, Routes } from 'react-router'
import { LoginPage } from './features/auth/LoginPage'

// アプリの入口。URLごとに表示する画面を切り替える
export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      {/* タスク一覧画面ができるまでは、トップにアクセスしたらログイン画面へ移動する */}
      <Route path="/" element={<Navigate to="/login" replace />} />
    </Routes>
  )
}
