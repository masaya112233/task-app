import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthContext } from '../auth/authContext'
import type { Role } from '../auth/authRepository'
import { ProfileMenu } from './ProfileMenu'

const logout = vi.fn<() => Promise<void>>()
const email = 'taro@example.com'

function renderMenu(role: Role = 'USER') {
  render(
    <MemoryRouter>
      <AuthContext value={{ user: { id: 1, email, role }, isLoading: false, login: vi.fn(), logout }}>
        <ProfileMenu email={email} />
        <p>メニューの外</p>
      </AuthContext>
    </MemoryRouter>,
  )
  return userEvent.setup()
}

const getProfileButton = () => screen.getByRole('button', { name: email })

function expectClosed() {
  expect(screen.queryByRole('list')).not.toBeInTheDocument()
  expect(getProfileButton()).toHaveAttribute('aria-expanded', 'false')
}

describe('ProfileMenu', () => {
  beforeEach(() => {
    logout.mockReset().mockResolvedValue()
  })

  it('最初は閉じていて、押すたびに開いたり閉じたりする', async () => {
    const user = renderMenu()
    expectClosed()

    await user.click(getProfileButton())
    expect(screen.getByRole('list')).toBeInTheDocument()
    expect(getProfileButton()).toHaveAttribute('aria-expanded', 'true')

    await user.click(getProfileButton())
    expectClosed()
  })

  it('一般ユーザーには「ユーザーを追加」を表示しない', async () => {
    const user = renderMenu('USER')

    await user.click(getProfileButton())

    expect(screen.getByRole('link', { name: 'パスワードを変更' })).toHaveAttribute(
      'href',
      '/settings/password',
    )
    expect(screen.queryByRole('link', { name: 'ユーザーを追加' })).not.toBeInTheDocument()
  })

  it('管理者には「ユーザーを追加」を表示する', async () => {
    const user = renderMenu('ADMIN')

    await user.click(getProfileButton())

    expect(screen.getByRole('link', { name: 'ユーザーを追加' })).toHaveAttribute(
      'href',
      '/settings/users/new',
    )
  })

  it('メニューの外を押すと閉じる', async () => {
    const user = renderMenu()
    await user.click(getProfileButton())

    await user.click(screen.getByText('メニューの外'))

    expectClosed()
  })

  it('Escで閉じて、プロフィールのボタンにフォーカスを戻す', async () => {
    const user = renderMenu()
    await user.click(getProfileButton())
    await user.tab()

    // Esc 以外のキーでは閉じない
    await user.keyboard('a')
    expect(screen.getByRole('list')).toBeInTheDocument()

    await user.keyboard('{Escape}')
    expectClosed()
    expect(getProfileButton()).toHaveFocus()
  })

  it.each(['パスワードを変更', 'ユーザーを追加'])('「%s」を押すと閉じる', async (name) => {
    const user = renderMenu('ADMIN')
    await user.click(getProfileButton())

    await user.click(screen.getByRole('link', { name }))

    expectClosed()
  })

  it('「ログアウト」を押すと、閉じてログアウトする', async () => {
    const user = renderMenu()
    await user.click(getProfileButton())

    await user.click(screen.getByRole('button', { name: 'ログアウト' }))

    expectClosed()
    expect(logout).toHaveBeenCalledTimes(1)
  })
})
