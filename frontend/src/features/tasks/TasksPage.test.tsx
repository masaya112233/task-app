import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { taskRepository } from './taskRepository'
import { TasksPage } from './TasksPage'

vi.mock('./taskRepository')

describe('TasksPage', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('読み込んだタスクが一覧に表示される', async () => {
    vi.mocked(taskRepository.list).mockResolvedValue([
      { id: 1, title: '買い物', done: false },
      { id: 2, title: '掃除', done: true },
    ])

    render(<TasksPage />)

    expect(await screen.findByRole('checkbox', { name: '買い物' })).not.toBeChecked()
    expect(screen.getByRole('checkbox', { name: '掃除' })).toBeChecked()
  })

  it('入力してEnterを押すと、タスクが追加されて入力欄が空になる', async () => {
    const user = userEvent.setup()
    vi.mocked(taskRepository.list).mockResolvedValue([])
    vi.mocked(taskRepository.create).mockResolvedValue({ id: 3, title: '買い物', done: false })
    render(<TasksPage />)

    await user.type(screen.getByLabelText('新しいタスク'), '買い物{Enter}')

    expect(await screen.findByRole('checkbox', { name: '買い物' })).toBeInTheDocument()
    expect(screen.getByLabelText('新しいタスク')).toHaveValue('')
    expect(taskRepository.create).toHaveBeenCalledWith('買い物')
  })

  it('タスクが0件なら、追加の方法を伝えるメッセージが表示される', async () => {
    vi.mocked(taskRepository.list).mockResolvedValue([])

    render(<TasksPage />)

    expect(
      await screen.findByText('タスクはまだありません。上の入力欄から追加できます'),
    ).toBeInTheDocument()
  })

  it('読み込みに失敗したら、エラーが表示される', async () => {
    vi.mocked(taskRepository.list).mockRejectedValue(new Error('サーバーに接続できませんでした'))

    render(<TasksPage />)

    expect(await screen.findByRole('alert')).toHaveTextContent('サーバーに接続できませんでした')
  })

  it('「未完了」タブを押すと、未完了のタスクだけが表示される', async () => {
    const user = userEvent.setup()
    vi.mocked(taskRepository.list).mockResolvedValue([
      { id: 1, title: '買い物', done: false },
      { id: 2, title: '掃除', done: true },
    ])
    render(<TasksPage />)
    await screen.findByRole('checkbox', { name: '掃除' })

    await user.click(screen.getByRole('tab', { name: '未完了' }))

    expect(screen.getByRole('checkbox', { name: '買い物' })).toBeInTheDocument()
    expect(screen.queryByRole('checkbox', { name: '掃除' })).not.toBeInTheDocument()
  })

  it('チェックすると、タスクが完了になる', async () => {
    const user = userEvent.setup()
    vi.mocked(taskRepository.list).mockResolvedValue([{ id: 1, title: '買い物', done: false }])
    vi.mocked(taskRepository.update).mockResolvedValue({ id: 1, title: '買い物', done: true })
    render(<TasksPage />)

    await user.click(await screen.findByRole('checkbox', { name: '買い物' }))

    expect(screen.getByRole('checkbox', { name: '買い物' })).toBeChecked()
    expect(taskRepository.update).toHaveBeenCalledWith({ id: 1, title: '買い物', done: true })
  })

  it('削除は、確認の「削除」を押したときにだけ行われる', async () => {
    const user = userEvent.setup()
    vi.mocked(taskRepository.list).mockResolvedValue([{ id: 1, title: '買い物', done: false }])
    vi.mocked(taskRepository.remove).mockResolvedValue()
    render(<TasksPage />)

    await user.click(await screen.findByRole('button', { name: '「買い物」を削除' }))
    expect(taskRepository.remove).not.toHaveBeenCalled()

    await user.click(screen.getByRole('button', { name: '削除' }))
    expect(taskRepository.remove).toHaveBeenCalledWith(1)
    expect(screen.queryByRole('checkbox', { name: '買い物' })).not.toBeInTheDocument()
    expect(
      screen.getByText('タスクはまだありません。上の入力欄から追加できます'),
    ).toBeInTheDocument()
  })
})
