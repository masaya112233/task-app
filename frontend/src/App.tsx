import { Navigate, Route, Routes } from 'react-router'
import { LoginPage } from './features/auth/LoginPage'
import { HeaderLayout } from './features/components/HeaderLayout'
import { ChangePasswordPage } from './features/settings/ChangePasswordPage'
import { TasksPage } from './features/tasks/TasksPage'
import { RequireAuth } from './features/auth/RequireAuth'

// アプリの入口。URLごとに表示する画面を切り替える
export function App() {
  return (
    <Routes>
      {/* ヘッダーなしの画面 */}
      <Route path="/login" element={<LoginPage />} />

      {/* ログインが必要な画面：RequireAuth の中に入れる */}
      <Route element={<RequireAuth />}>
        {/* ヘッダー付きの画面：HeaderLayout の中に入れた画面にだけヘッダーが出る */}
        <Route element={<HeaderLayout />}>
          <Route path="/tasks" element={<TasksPage />} />
          <Route path="/settings/password" element={<ChangePasswordPage />} />
        </Route>
      </Route>

      {/* トップにアクセスしたらログイン画面へ移動する */}
      <Route path="/" element={<Navigate to="/login" replace />} />
    </Routes>
  )
}
