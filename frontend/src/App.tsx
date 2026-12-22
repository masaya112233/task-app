import { Navigate, Route, Routes } from 'react-router'
import { LoginPage } from './features/auth/LoginPage'
import { HeaderLayout } from './features/components/HeaderLayout'
import { ChangePasswordPage } from './features/settings/ChangePasswordPage'
import { CreateUserPage } from './features/settings/CreateUserPage'
import { TasksPage } from './features/tasks/TasksPage'
import { RequireAdmin } from './features/auth/RequireAdmin'
import { RequireAuth } from './features/auth/RequireAuth'

// URL ごとに表示する画面を切り替える
export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />

      <Route element={<RequireAuth />}>
        <Route element={<HeaderLayout />}>
          <Route path="/tasks" element={<TasksPage />} />
          <Route path="/settings/password" element={<ChangePasswordPage />} />
          <Route element={<RequireAdmin />}>
            <Route path="/settings/users/new" element={<CreateUserPage />} />
          </Route>
        </Route>
      </Route>

      <Route path="/" element={<Navigate to="/login" replace />} />
    </Routes>
  )
}
