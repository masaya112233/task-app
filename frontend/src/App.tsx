import { Navigate, Route, Routes } from 'react-router'
import { LoginPage } from './features/auth/LoginPage'
import { TasksPage } from './features/tasks/TasksPage'

// アプリの入口。URLごとに表示する画面を切り替える
export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/tasks" element={<TasksPage />} />
      {/* トップにアクセスしたらログイン画面へ移動する */}
      <Route path="/" element={<Navigate to="/login" replace />} />
    </Routes>
  )
}
