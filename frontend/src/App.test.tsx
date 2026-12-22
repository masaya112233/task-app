import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { App } from './App'
import { AuthProvider } from './features/auth/AuthProvider'
import { authRepository } from './features/auth/authRepository'
import { taskRepository } from './features/tasks/taskRepository'

vi.mock('./features/auth/authRepository')
vi.mock('./features/tasks/taskRepository')

// 指定した URL を開いた状態で、アプリ全体を表示する
function renderApp(url: string) {
  render(
    <MemoryRouter initialEntries={[url]}>
      <AuthProvider>
        <App />
      </AuthProvider>
    </MemoryRouter>,
  )
}

describe('App', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(taskRepository.list).mockResolvedValue([])
  })

  it('ログインしていなければ、タスク画面を開いてもログイン画面になる', async () => {
    vi.mocked(authRepository.me).mockResolvedValue(null)

    renderApp('/tasks')

    expect(await screen.findByRole('heading', { name: 'ログイン' })).toBeInTheDocument()
    expect(taskRepository.list).not.toHaveBeenCalled()
  })

  it('ログインすると、タスク画面に移動する', async () => {
    const user = userEvent.setup()
    vi.mocked(authRepository.me).mockResolvedValue(null)
    vi.mocked(authRepository.login).mockResolvedValue({
      id: 1,
      email: 'taro@example.com',
      role: 'USER',
    })
    renderApp('/login')

    await user.type(await screen.findByLabelText('メールアドレス'), 'taro@example.com')
    await user.type(screen.getByLabelText('パスワード'), 'password123')
    await user.click(screen.getByRole('button', { name: 'ログイン' }))

    expect(await screen.findByRole('heading', { name: 'マイタスク' })).toBeInTheDocument()
    expect(authRepository.login).toHaveBeenCalledWith('taro@example.com', 'password123')
  })

  it('ログインに失敗したら、エラーが表示されてログイン画面に残る', async () => {
    const user = userEvent.setup()
    vi.mocked(authRepository.me).mockResolvedValue(null)
    vi.mocked(authRepository.login).mockRejectedValue(
      new Error('メールアドレスまたはパスワードが正しくありません'),
    )
    renderApp('/login')

    await user.type(await screen.findByLabelText('メールアドレス'), 'taro@example.com')
    await user.type(screen.getByLabelText('パスワード'), 'wrongpassword')
    await user.click(screen.getByRole('button', { name: 'ログイン' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'メールアドレスまたはパスワードが正しくありません',
    )
    expect(screen.getByRole('heading', { name: 'ログイン' })).toBeInTheDocument()
  })

  it('一般ユーザーがユーザー登録画面を開くと、タスク画面に移動する', async () => {
    vi.mocked(authRepository.me).mockResolvedValue({
      id: 1,
      email: 'taro@example.com',
      role: 'USER',
    })

    renderApp('/settings/users/new')

    expect(await screen.findByRole('heading', { name: 'マイタスク' })).toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: 'ユーザーを追加' })).not.toBeInTheDocument()
  })

  it('管理者なら、ユーザー登録画面を開ける', async () => {
    vi.mocked(authRepository.me).mockResolvedValue({
      id: 1,
      email: 'boss@example.com',
      role: 'ADMIN',
    })

    renderApp('/settings/users/new')

    expect(await screen.findByRole('heading', { name: 'ユーザーを追加' })).toBeInTheDocument()
  })

  it('ログアウトすると、ログイン画面に戻る', async () => {
    const user = userEvent.setup()
    vi.mocked(authRepository.me).mockResolvedValue({
      id: 1,
      email: 'taro@example.com',
      role: 'USER',
    })
    vi.mocked(authRepository.logout).mockResolvedValue()
    renderApp('/tasks')

    await user.click(await screen.findByRole('button', { name: 'taro@example.com' }))
    await user.click(screen.getByRole('button', { name: 'ログアウト' }))

    expect(await screen.findByRole('heading', { name: 'ログイン' })).toBeInTheDocument()
    expect(authRepository.logout).toHaveBeenCalledTimes(1)
  })
})
