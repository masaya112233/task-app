import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthContext } from './authContext'
import type { User } from './authRepository'
import { LoginPage } from './LoginPage'

const login = vi.fn<(email: string, password: string) => Promise<void>>()

function renderLoginPage(user: User | null = null) {
  render(
    <MemoryRouter initialEntries={['/login']}>
      <AuthContext value={{ user, isLoading: false, login, logout: vi.fn() }}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/tasks" element={<p>タスク画面</p>} />
        </Routes>
      </AuthContext>
    </MemoryRouter>,
  )
  return userEvent.setup()
}

const getEmail = () => screen.getByLabelText('メールアドレス')
const getPassword = () => screen.getByLabelText('パスワード')

describe('LoginPage', () => {
  beforeEach(() => {
    login.mockReset().mockResolvedValue()
  })

  it('パスワードは、入力した文字が隠れる欄になっている', () => {
    renderLoginPage()

    expect(getPassword()).toHaveAttribute('type', 'password')
  })

  it('Enterでも送信できる', async () => {
    const user = renderLoginPage()

    await user.type(getEmail(), 'taro@example.com')
    await user.type(getPassword(), 'password123{Enter}')

    expect(login).toHaveBeenCalledExactlyOnceWith('taro@example.com', 'password123')
  })

  it('ログイン済みなら、タスク画面に移動する', () => {
    renderLoginPage({ id: 1, email: 'taro@example.com', role: 'USER' })

    expect(screen.getByText('タスク画面')).toBeInTheDocument()
  })

  it('通信中はボタンを押せず、Enterでも二重に送らない', async () => {
    login.mockReturnValue(new Promise(() => {}))
    const user = renderLoginPage()

    await user.click(screen.getByRole('button', { name: 'ログイン' }))
    expect(screen.getByRole('button', { name: 'ログイン中…' })).toBeDisabled()

    fireEvent.submit(getEmail())
    expect(login).toHaveBeenCalledTimes(1)
  })

  it('失敗したら入力を残してボタンを押せる状態に戻し、次に送信するとエラーが消える', async () => {
    login.mockRejectedValueOnce(new Error('サーバーに接続できませんでした'))
    const user = renderLoginPage()
    await user.type(getEmail(), 'taro@example.com')

    await user.click(screen.getByRole('button', { name: 'ログイン' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('サーバーに接続できませんでした')
    expect(getEmail()).toHaveValue('taro@example.com')
    expect(screen.getByRole('button', { name: 'ログイン' })).toBeEnabled()

    await user.click(screen.getByRole('button', { name: 'ログイン' }))
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('Error以外で失敗したら、決まったメッセージを表示する', async () => {
    login.mockRejectedValue('不明なエラー')
    const user = renderLoginPage()

    await user.click(screen.getByRole('button', { name: 'ログイン' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('ログインに失敗しました')
  })
})
