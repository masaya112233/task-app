import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { ChangePasswordPage } from './ChangePasswordPage'
import { userRepository } from './userRepository'

// MIN_PASSWORD_LENGTH は本物のまま使い、通信する部分だけを偽物にする
vi.mock('./userRepository', async (importOriginal) => ({
  ...(await importOriginal<typeof import('./userRepository')>()),
  userRepository: { createUser: vi.fn(), changePassword: vi.fn() },
}))

const getCurrent = () => screen.getByLabelText('現在のパスワード')
const getNew = () => screen.getByLabelText('新しいパスワード（8文字以上）')
const getConfirm = () => screen.getByLabelText('新しいパスワード（確認）')
const getSubmit = () => screen.getByRole('button', { name: '変更する' })

type Input = { current?: string; next?: string; confirm?: string }

// 入力欄を埋めて送信する（書かなかった欄は空のまま）
async function fillAndSubmit(user: ReturnType<typeof userEvent.setup>, input: Input) {
  if (input.current) await user.type(getCurrent(), input.current)
  if (input.next) await user.type(getNew(), input.next)
  if (input.confirm) await user.type(getConfirm(), input.confirm)
  await user.click(getSubmit())
}

const validInput = { current: 'oldpassword', next: 'newpassword', confirm: 'newpassword' }

describe('ChangePasswordPage', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('入力した文字が隠れる欄になっている', () => {
    render(<ChangePasswordPage />)

    for (const input of [getCurrent(), getNew(), getConfirm()]) {
      expect(input).toHaveAttribute('type', 'password')
    }
  })

  it.each<[string, Input, string]>([
    ['現在のパスワードが空欄', { ...validInput, current: '' }, '現在のパスワードを入力してください'],
    ['現在のパスワードが空白だけ', { ...validInput, current: '  ' }, '現在のパスワードを入力してください'],
    ['新しいパスワードが空欄', { ...validInput, next: '' }, '新しいパスワードを入力してください'],
    ['新しいパスワードが空白だけ', { ...validInput, next: '         ' }, '新しいパスワードを入力してください'],
    [
      '新しいパスワードが7文字',
      { ...validInput, next: '1234567', confirm: '1234567' },
      '新しいパスワードは8文字以上で入力してください',
    ],
    [
      '確認用と一致しない',
      { ...validInput, confirm: 'different' },
      '新しいパスワードと確認用のパスワードが一致しません',
    ],
  ])('%sなら、エラーを表示して送らない', async (_name, input, message) => {
    const user = userEvent.setup()
    render(<ChangePasswordPage />)

    await fillAndSubmit(user, input)

    expect(screen.getByRole('alert')).toHaveTextContent(message)
    expect(userRepository.changePassword).not.toHaveBeenCalled()
  })

  it('新しいパスワードが8文字ちょうどなら、変更できる', async () => {
    const user = userEvent.setup()
    render(<ChangePasswordPage />)

    await fillAndSubmit(user, { current: 'oldpassword', next: '12345678', confirm: '12345678' })

    expect(userRepository.changePassword).toHaveBeenCalledWith('oldpassword', '12345678')
  })

  it('成功したらメッセージを表示し、入力欄を空にする', async () => {
    const user = userEvent.setup()
    render(<ChangePasswordPage />)

    await fillAndSubmit(user, validInput)

    expect(await screen.findByRole('status')).toHaveTextContent('パスワードを変更しました')
    expect(userRepository.changePassword).toHaveBeenCalledExactlyOnceWith(
      'oldpassword',
      'newpassword',
    )
    for (const input of [getCurrent(), getNew(), getConfirm()]) {
      expect(input).toHaveValue('')
    }
  })

  it('成功の後に入力の間違いで送信すると、成功のメッセージは消える', async () => {
    const user = userEvent.setup()
    render(<ChangePasswordPage />)
    await fillAndSubmit(user, validInput)
    await screen.findByRole('status')

    await user.click(getSubmit())

    expect(screen.getByRole('alert')).toBeInTheDocument()
    expect(screen.queryByRole('status')).not.toBeInTheDocument()
  })

  it('失敗したらエラーを表示して入力を残し、やり直して成功するとエラーが消える', async () => {
    const user = userEvent.setup()
    vi.mocked(userRepository.changePassword).mockRejectedValueOnce(
      new Error('現在のパスワードが正しくありません'),
    )
    render(<ChangePasswordPage />)

    await fillAndSubmit(user, validInput)
    expect(await screen.findByRole('alert')).toHaveTextContent('現在のパスワードが正しくありません')
    expect(getCurrent()).toHaveValue('oldpassword')
    expect(getNew()).toHaveValue('newpassword')

    await user.click(getSubmit())
    expect(await screen.findByRole('status')).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('Error以外で失敗したら、決まったメッセージを表示する', async () => {
    const user = userEvent.setup()
    vi.mocked(userRepository.changePassword).mockRejectedValue('不明なエラー')
    render(<ChangePasswordPage />)

    await fillAndSubmit(user, validInput)

    expect(await screen.findByRole('alert')).toHaveTextContent('パスワードの変更に失敗しました')
  })

  it('通信中はボタンを押せず、Enterでも二重に送らない', async () => {
    const user = userEvent.setup()
    vi.mocked(userRepository.changePassword).mockReturnValue(new Promise(() => {}))
    render(<ChangePasswordPage />)

    await fillAndSubmit(user, validInput)
    expect(screen.getByRole('button', { name: '変更中…' })).toBeDisabled()

    fireEvent.submit(getCurrent())
    expect(userRepository.changePassword).toHaveBeenCalledTimes(1)
  })
})
