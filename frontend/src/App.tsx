import { Navigate, Route, Routes } from 'react-router'
import { LoginPage } from './features/auth/LoginPage'
import { HeaderLayout } from './features/components/HeaderLayout'
import { TasksPage } from './features/tasks/TasksPage'

// アプリの入口。URLごとに表示する画面を切り替える
export function App() {
  return (
    <Routes>
      {/* ヘッダーなしの画面 */}
      <Route path="/login" element={<LoginPage />} />

      {/* ヘッダー付きの画面：HeaderLayout の中に入れた画面にだけヘッダーが出る */}
      <Route element={<HeaderLayout />}>
        <Route path="/tasks" element={<TasksPage />} />
      </Route>

      {/* トップにアクセスしたらログイン画面へ移動する */}
      <Route path="/" element={<Navigate to="/login" replace />} />
    </Routes>
  )
}
