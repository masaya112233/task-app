import { act, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { App } from './App'
import { fetchWithTokenRefresh } from './features/api/fetchWithTokenRefresh'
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
    vi.mocked(taskRepository.fetchTasks).mockResolvedValue([])
  })

  it('ログインしていなければ、タスク画面を開いてもログイン画面になる', async () => {
    vi.mocked(authRepository.fetchCurrentUser).mockResolvedValue(null)

    renderApp('/tasks')

    expect(await screen.findByRole('heading', { name: 'ログイン' })).toBeInTheDocument()
    expect(taskRepository.fetchTasks).not.toHaveBeenCalled()
  })

  it('ログインすると、タスク画面に移動する', async () => {
    const user = userEvent.setup()
    vi.mocked(authRepository.fetchCurrentUser).mockResolvedValue(null)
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
    vi.mocked(authRepository.fetchCurrentUser).mockResolvedValue(null)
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
    vi.mocked(authRepository.fetchCurrentUser).mockResolvedValue({
      id: 1,
      email: 'taro@example.com',
      role: 'USER',
    })

    renderApp('/settings/users/new')

    expect(await screen.findByRole('heading', { name: 'マイタスク' })).toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: 'ユーザーを追加' })).not.toBeInTheDocument()
  })

  it('管理者なら、ユーザー登録画面を開ける', async () => {
    vi.mocked(authRepository.fetchCurrentUser).mockResolvedValue({
      id: 1,
      email: 'boss@example.com',
      role: 'ADMIN',
    })

    renderApp('/settings/users/new')

    expect(await screen.findByRole('heading', { name: 'ユーザーを追加' })).toBeInTheDocument()
  })

  it('ログアウトすると、ログイン画面に戻る', async () => {
    const user = userEvent.setup()
    vi.mocked(authRepository.fetchCurrentUser).mockResolvedValue({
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

  it('ログイン状態の確認中は、ログイン画面に移動せずに待つ', () => {
    vi.mocked(authRepository.fetchCurrentUser).mockReturnValue(new Promise(() => {}))

    renderApp('/tasks')

    expect(screen.getByText('読み込み中…')).toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: 'ログイン' })).not.toBeInTheDocument()
  })

  it('ログイン状態の確認に失敗したら、ログイン画面になる', async () => {
    vi.mocked(authRepository.fetchCurrentUser).mockRejectedValue(new Error('サーバーに接続できませんでした'))

    renderApp('/tasks')

    expect(await screen.findByRole('heading', { name: 'ログイン' })).toBeInTheDocument()
  })

  it.each(['/settings/password', '/settings/users/new'])(
    'ログインしていなければ、%s を開いてもログイン画面になる',
    async (url) => {
      vi.mocked(authRepository.fetchCurrentUser).mockResolvedValue(null)

      renderApp(url)

      expect(await screen.findByRole('heading', { name: 'ログイン' })).toBeInTheDocument()
    },
  )

  it.each([
    ['ログインしていなければログイン画面', null, 'ログイン'],
    ['ログイン中ならタスク画面', { id: 1, email: 'taro@example.com', role: 'USER' }, 'マイタスク'],
  ] as const)('トップを開くと、%sになる', async (_name, currentUser, heading) => {
    vi.mocked(authRepository.fetchCurrentUser).mockResolvedValue(currentUser)

    renderApp('/')

    expect(await screen.findByRole('heading', { name: heading })).toBeInTheDocument()
  })

  it('メニューからパスワード変更画面を開き、見出しからタスク画面に戻れる', async () => {
    const user = userEvent.setup()
    vi.mocked(authRepository.fetchCurrentUser).mockResolvedValue({
      id: 1,
      email: 'taro@example.com',
      role: 'USER',
    })
    renderApp('/tasks')

    await user.click(await screen.findByRole('button', { name: 'taro@example.com' }))
    await user.click(screen.getByRole('link', { name: 'パスワードを変更' }))
    expect(screen.getByRole('heading', { name: 'パスワードを変更' })).toBeInTheDocument()

    await user.click(screen.getByRole('link', { name: 'タスク管理アプリ' }))
    expect(await screen.findByRole('heading', { name: 'マイタスク' })).toBeInTheDocument()
  })

  it('ログアウトの通信に失敗しても、ログイン画面に戻る', async () => {
    const user = userEvent.setup()
    vi.mocked(authRepository.fetchCurrentUser).mockResolvedValue({
      id: 1,
      email: 'taro@example.com',
      role: 'USER',
    })
    vi.mocked(authRepository.logout).mockRejectedValue(new Error('サーバーに接続できませんでした'))
    renderApp('/tasks')

    await user.click(await screen.findByRole('button', { name: 'taro@example.com' }))
    await user.click(screen.getByRole('button', { name: 'ログアウト' }))

    expect(await screen.findByRole('heading', { name: 'ログイン' })).toBeInTheDocument()
  })

  it('使っている途中でログインが切れたら、ログイン画面に移動する', async () => {
    vi.mocked(authRepository.fetchCurrentUser).mockResolvedValue({
      id: 1,
      email: 'taro@example.com',
      role: 'USER',
    })
    renderApp('/tasks')
    await screen.findByRole('heading', { name: 'マイタスク' })

    // どの通信も 401 を返す状況（トークンの作り直しにも失敗する）
    vi.stubGlobal('fetch', async () => new Response(null, { status: 401 }))
    await act(async () => {
      await fetchWithTokenRefresh('/api/tasks')
    })
    vi.unstubAllGlobals()

    expect(screen.getByRole('heading', { name: 'ログイン' })).toBeInTheDocument()
  })
})
