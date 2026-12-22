import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { CreateUserPage } from './CreateUserPage'
import { userRepository } from './userRepository'

// MIN_PASSWORD_LENGTH は本物のまま使い、通信する部分だけを偽物にする
vi.mock('./userRepository', async (importOriginal) => ({
  ...(await importOriginal<typeof import('./userRepository')>()),
  userRepository: { createUser: vi.fn(), changePassword: vi.fn() },
}))

const getEmail = () => screen.getByLabelText('メールアドレス')
const getPassword = () => screen.getByLabelText('初期パスワード（8文字以上）')
const getConfirm = () => screen.getByLabelText('初期パスワード（確認）')
const getSubmit = () => screen.getByRole('button', { name: '登録する' })

type Input = { email?: string; password?: string; confirm?: string }

// 入力欄を埋めて送信する（書かなかった欄は空のまま）
async function fillAndSubmit(user: ReturnType<typeof userEvent.setup>, input: Input) {
  if (input.email) await user.type(getEmail(), input.email)
  if (input.password) await user.type(getPassword(), input.password)
  if (input.confirm) await user.type(getConfirm(), input.confirm)
  await user.click(getSubmit())
}

const validInput = { email: 'taro@example.com', password: 'password123', confirm: 'password123' }

describe('CreateUserPage', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it.each<[string, Input, string]>([
    ['メールアドレスが空欄', { ...validInput, email: '' }, 'メールアドレスを入力してください'],
    ['初期パスワードが空欄', { ...validInput, password: '' }, '初期パスワードを入力してください'],
    ['初期パスワードが空白だけ', { ...validInput, password: '         ' }, '初期パスワードを入力してください'],
    [
      '初期パスワードが7文字',
      { ...validInput, password: '1234567', confirm: '1234567' },
      '初期パスワードは8文字以上で入力してください',
    ],
    [
      '確認用と一致しない',
      { ...validInput, confirm: 'different' },
      '初期パスワードと確認用のパスワードが一致しません',
    ],
  ])('%sなら、エラーを表示して送らない', async (_name, input, message) => {
    const user = userEvent.setup()
    render(<CreateUserPage />)

    await fillAndSubmit(user, input)

    expect(screen.getByRole('alert')).toHaveTextContent(message)
    expect(userRepository.createUser).not.toHaveBeenCalled()
  })

  it('初期パスワードが8文字ちょうどなら、登録できる', async () => {
    const user = userEvent.setup()
    render(<CreateUserPage />)

    await fillAndSubmit(user, { ...validInput, password: '12345678', confirm: '12345678' })

    expect(userRepository.createUser).toHaveBeenCalledWith('taro@example.com', '12345678')
  })

  it('成功したら登録したメールアドレスを表示し、入力欄を空にする', async () => {
    const user = userEvent.setup()
    render(<CreateUserPage />)

    await fillAndSubmit(user, validInput)

    expect(await screen.findByRole('status')).toHaveTextContent('taro@example.com を登録しました')
    expect(userRepository.createUser).toHaveBeenCalledExactlyOnceWith(
      'taro@example.com',
      'password123',
    )
    for (const input of [getEmail(), getPassword(), getConfirm()]) {
      expect(input).toHaveValue('')
    }
  })

  it('続けて次の人を登録できる', async () => {
    const user = userEvent.setup()
    render(<CreateUserPage />)
    await fillAndSubmit(user, validInput)
    await screen.findByText(/taro@example.com を登録しました/)

    await fillAndSubmit(user, { ...validInput, email: 'hanako@example.com' })

    expect(await screen.findByText(/hanako@example.com を登録しました/)).toBeInTheDocument()
    expect(screen.queryByText(/taro@example.com/)).not.toBeInTheDocument()
  })

  it('メールアドレスの形式はサーバーが調べるので、そのまま送ってエラーを表示する', async () => {
    const user = userEvent.setup()
    vi.mocked(userRepository.createUser).mockRejectedValue(
      new Error('メールアドレスの形式が正しくありません'),
    )
    render(<CreateUserPage />)

    await fillAndSubmit(user, { ...validInput, email: 'abc' })

    expect(userRepository.createUser).toHaveBeenCalledWith('abc', 'password123')
    expect(await screen.findByRole('alert')).toHaveTextContent(
      'メールアドレスの形式が正しくありません',
    )
  })

  it('失敗したらエラーを表示し、入力した内容を残す', async () => {
    const user = userEvent.setup()
    vi.mocked(userRepository.createUser).mockRejectedValue(
      new Error('このメールアドレスはすでに登録されています'),
    )
    render(<CreateUserPage />)

    await fillAndSubmit(user, validInput)

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'このメールアドレスはすでに登録されています',
    )
    expect(getEmail()).toHaveValue('taro@example.com')
    expect(getPassword()).toHaveValue('password123')
    expect(screen.queryByRole('status')).not.toBeInTheDocument()
  })

  it('Error以外で失敗したら、決まったメッセージを表示する', async () => {
    const user = userEvent.setup()
    vi.mocked(userRepository.createUser).mockRejectedValue('不明なエラー')
    render(<CreateUserPage />)

    await fillAndSubmit(user, validInput)

    expect(await screen.findByRole('alert')).toHaveTextContent('ユーザーの登録に失敗しました')
  })

  it('通信中はボタンを押せず、Enterでも二重に送らない', async () => {
    const user = userEvent.setup()
    vi.mocked(userRepository.createUser).mockReturnValue(new Promise(() => {}))
    render(<CreateUserPage />)

    await fillAndSubmit(user, validInput)
    expect(screen.getByRole('button', { name: '登録中…' })).toBeDisabled()

    fireEvent.submit(getEmail())
    expect(userRepository.createUser).toHaveBeenCalledTimes(1)
  })

  it('成功の後に入力の間違いで送信すると、成功のメッセージは消える', async () => {
    const user = userEvent.setup()
    render(<CreateUserPage />)
    await fillAndSubmit(user, validInput)
    await screen.findByRole('status')

    await user.click(getSubmit())

    expect(screen.getByRole('alert')).toBeInTheDocument()
    expect(screen.queryByRole('status')).not.toBeInTheDocument()
  })
})
