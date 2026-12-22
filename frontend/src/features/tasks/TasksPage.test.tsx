import { fireEvent, render, screen } from '@testing-library/react'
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
    vi.mocked(taskRepository.fetchTasks).mockResolvedValue([
      { id: 1, title: '買い物', done: false },
      { id: 2, title: '掃除', done: true },
    ])

    render(<TasksPage />)

    expect(await screen.findByRole('checkbox', { name: '買い物' })).not.toBeChecked()
    expect(screen.getByRole('checkbox', { name: '掃除' })).toBeChecked()
  })

  it('入力してEnterを押すと、タスクが追加されて入力欄が空になる', async () => {
    const user = userEvent.setup()
    vi.mocked(taskRepository.fetchTasks).mockResolvedValue([])
    vi.mocked(taskRepository.createTask).mockResolvedValue({ id: 3, title: '買い物', done: false })
    render(<TasksPage />)

    await user.type(screen.getByLabelText('新しいタスク'), '買い物{Enter}')

    expect(await screen.findByRole('checkbox', { name: '買い物' })).toBeInTheDocument()
    expect(screen.getByLabelText('新しいタスク')).toHaveValue('')
    expect(taskRepository.createTask).toHaveBeenCalledWith('買い物')
  })

  it('タスクが0件なら、追加の方法を伝えるメッセージが表示される', async () => {
    vi.mocked(taskRepository.fetchTasks).mockResolvedValue([])

    render(<TasksPage />)

    expect(
      await screen.findByText('タスクはまだありません。上の入力欄から追加できます'),
    ).toBeInTheDocument()
  })

  it('読み込みに失敗したら、エラーが表示される', async () => {
    vi.mocked(taskRepository.fetchTasks).mockRejectedValue(new Error('サーバーに接続できませんでした'))

    render(<TasksPage />)

    expect(await screen.findByRole('alert')).toHaveTextContent('サーバーに接続できませんでした')
  })

  it('「未完了」タブを押すと、未完了のタスクだけが表示される', async () => {
    const user = userEvent.setup()
    vi.mocked(taskRepository.fetchTasks).mockResolvedValue([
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
    vi.mocked(taskRepository.fetchTasks).mockResolvedValue([{ id: 1, title: '買い物', done: false }])
    vi.mocked(taskRepository.updateTask).mockResolvedValue({ id: 1, title: '買い物', done: true })
    render(<TasksPage />)

    await user.click(await screen.findByRole('checkbox', { name: '買い物' }))

    expect(screen.getByRole('checkbox', { name: '買い物' })).toBeChecked()
    expect(taskRepository.updateTask).toHaveBeenCalledWith({ id: 1, title: '買い物', done: true })
  })

  it('削除は、確認の「削除」を押したときにだけ行われる', async () => {
    const user = userEvent.setup()
    vi.mocked(taskRepository.fetchTasks).mockResolvedValue([{ id: 1, title: '買い物', done: false }])
    vi.mocked(taskRepository.deleteTask).mockResolvedValue()
    render(<TasksPage />)

    await user.click(await screen.findByRole('button', { name: '「買い物」を削除' }))
    expect(taskRepository.deleteTask).not.toHaveBeenCalled()

    await user.click(screen.getByRole('button', { name: '削除' }))
    expect(taskRepository.deleteTask).toHaveBeenCalledWith(1)
    expect(screen.queryByRole('checkbox', { name: '買い物' })).not.toBeInTheDocument()
    expect(
      screen.getByText('タスクはまだありません。上の入力欄から追加できます'),
    ).toBeInTheDocument()
  })

  it('読み込みが終わるまで、「読み込み中…」と表示される', () => {
    vi.mocked(taskRepository.fetchTasks).mockReturnValue(new Promise(() => {}))

    render(<TasksPage />)

    expect(screen.getByText('読み込み中…')).toBeInTheDocument()
  })

  it('Error以外で読み込みに失敗したら、決まったメッセージが表示される', async () => {
    vi.mocked(taskRepository.fetchTasks).mockRejectedValue('不明なエラー')

    render(<TasksPage />)

    expect(await screen.findByRole('alert')).toHaveTextContent('タスクの読み込みに失敗しました')
  })

  it.each([
    ['未完了', '未完了のタスクはありません', { id: 1, title: '掃除', done: true }],
    ['完了', '完了したタスクはありません', { id: 1, title: '買い物', done: false }],
  ])('「%s」タブが0件なら、「%s」と表示される', async (tab, message, task) => {
    const user = userEvent.setup()
    vi.mocked(taskRepository.fetchTasks).mockResolvedValue([task])
    render(<TasksPage />)
    await screen.findByRole('checkbox', { name: task.title })

    await user.click(screen.getByRole('tab', { name: tab }))

    expect(screen.getByText(message)).toBeInTheDocument()
  })

  it('「完了」タブは完了だけ、「すべて」タブに戻すと全部が表示される', async () => {
    const user = userEvent.setup()
    vi.mocked(taskRepository.fetchTasks).mockResolvedValue([
      { id: 1, title: '買い物', done: false },
      { id: 2, title: '掃除', done: true },
    ])
    render(<TasksPage />)
    await screen.findByRole('checkbox', { name: '買い物' })
    expect(screen.getByRole('tab', { name: 'すべて' })).toHaveAttribute('aria-selected', 'true')

    await user.click(screen.getByRole('tab', { name: '完了' }))
    expect(screen.queryByRole('checkbox', { name: '買い物' })).not.toBeInTheDocument()
    expect(screen.getByRole('checkbox', { name: '掃除' })).toBeInTheDocument()
    expect(screen.getByRole('tab', { name: '完了' })).toHaveAttribute('aria-selected', 'true')
    expect(screen.getByRole('tab', { name: 'すべて' })).toHaveAttribute('aria-selected', 'false')

    await user.click(screen.getByRole('tab', { name: 'すべて' }))
    expect(screen.getAllByRole('checkbox')).toHaveLength(2)
  })

  it('「未完了」タブでチェックすると、一覧から消える', async () => {
    const user = userEvent.setup()
    vi.mocked(taskRepository.fetchTasks).mockResolvedValue([{ id: 1, title: '買い物', done: false }])
    vi.mocked(taskRepository.updateTask).mockResolvedValue({ id: 1, title: '買い物', done: true })
    render(<TasksPage />)
    await screen.findByRole('checkbox', { name: '買い物' })
    await user.click(screen.getByRole('tab', { name: '未完了' }))

    await user.click(screen.getByRole('checkbox', { name: '買い物' }))

    expect(await screen.findByText('未完了のタスクはありません')).toBeInTheDocument()
  })

  it('編集すると、そのタスクの名前だけが変わる', async () => {
    const user = userEvent.setup()
    vi.mocked(taskRepository.fetchTasks).mockResolvedValue([
      { id: 1, title: '買い物', done: false },
      { id: 2, title: '掃除', done: true },
    ])
    vi.mocked(taskRepository.updateTask).mockResolvedValue({ id: 1, title: '買い物メモ', done: false })
    render(<TasksPage />)

    await user.click(await screen.findByRole('button', { name: '「買い物」を編集' }))
    await user.type(screen.getByLabelText('タスク名を編集'), 'メモ{Enter}')

    expect(await screen.findByRole('checkbox', { name: '買い物メモ' })).toBeInTheDocument()
    expect(screen.queryByRole('checkbox', { name: '買い物' })).not.toBeInTheDocument()
    expect(screen.getByRole('checkbox', { name: '掃除' })).toBeChecked()
  })

  it('削除すると、そのタスクだけが消える', async () => {
    const user = userEvent.setup()
    vi.mocked(taskRepository.fetchTasks).mockResolvedValue([
      { id: 1, title: '買い物', done: false },
      { id: 2, title: '掃除', done: false },
    ])
    vi.mocked(taskRepository.deleteTask).mockResolvedValue()
    render(<TasksPage />)

    await user.click(await screen.findByRole('button', { name: '「買い物」を削除' }))
    await user.click(screen.getByRole('button', { name: '削除' }))

    expect(screen.queryByText(/買い物/)).not.toBeInTheDocument()
    expect(screen.getByRole('checkbox', { name: '掃除' })).toBeInTheDocument()
  })

  describe('タスクの追加', () => {
    // 入力欄が使える状態にして、入力欄を返す
    async function renderWithTasks() {
      vi.mocked(taskRepository.fetchTasks).mockResolvedValue([{ id: 1, title: '掃除', done: true }])
      render(<TasksPage />)
      await screen.findByRole('checkbox', { name: '掃除' })
      return screen.getByLabelText('新しいタスク')
    }

    it('前後の空白を除いて送り、一覧の先頭に表示する', async () => {
      const user = userEvent.setup()
      vi.mocked(taskRepository.createTask).mockResolvedValue({ id: 2, title: '買い物', done: false })
      const input = await renderWithTasks()

      await user.type(input, '  買い物  {Enter}')

      expect(taskRepository.createTask).toHaveBeenCalledExactlyOnceWith('買い物')
      await screen.findByRole('checkbox', { name: '買い物' })
      const items = screen.getAllByRole('listitem')
      expect(items).toHaveLength(2)
      expect(items[0]).toHaveTextContent('買い物')
      expect(items[1]).toHaveTextContent('掃除')
    })

    it.each(['', '   '])('空欄（"%s"）なら、追加しない', async (title) => {
      const user = userEvent.setup()
      const input = await renderWithTasks()

      await user.type(input, `${title}{Enter}`)

      expect(taskRepository.createTask).not.toHaveBeenCalled()
    })

    // Safari は isComposing ではなく、keyCode 229 で変換中だとわかる
    it.each([
      ['isComposingがtrue', { isComposing: true }],
      ['keyCodeが229', { keyCode: 229 }],
    ])('日本語の変換を確定するEnter（%s）では、追加しない', async (_name, composing) => {
      const user = userEvent.setup()
      const input = await renderWithTasks()
      await user.type(input, '買い物')

      fireEvent.keyDown(input, { key: 'Enter', ...composing })

      expect(taskRepository.createTask).not.toHaveBeenCalled()
      expect(input).toHaveValue('買い物')
    })

    it('通信中にEnterを連打しても、1回だけ送る', async () => {
      const user = userEvent.setup()
      vi.mocked(taskRepository.createTask).mockReturnValue(new Promise(() => {}))
      const input = await renderWithTasks()

      await user.type(input, '買い物{Enter}{Enter}{Enter}')

      expect(taskRepository.createTask).toHaveBeenCalledTimes(1)
    })

    it('失敗したらエラーを表示して入力を残し、やり直して成功するとエラーが消える', async () => {
      const user = userEvent.setup()
      vi.mocked(taskRepository.createTask)
        .mockRejectedValueOnce(new Error('タスク名は200文字以内で入力してください'))
        .mockResolvedValueOnce({ id: 2, title: '買い物', done: false })
      const input = await renderWithTasks()

      await user.type(input, '買い物{Enter}')
      expect(await screen.findByRole('alert')).toHaveTextContent(
        'タスク名は200文字以内で入力してください',
      )
      expect(input).toHaveValue('買い物')

      await user.type(input, '{Enter}')
      expect(await screen.findByRole('checkbox', { name: '買い物' })).toBeInTheDocument()
      expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    })

    it('Error以外で失敗したら、決まったメッセージを表示する', async () => {
      const user = userEvent.setup()
      vi.mocked(taskRepository.createTask).mockRejectedValue('不明なエラー')
      const input = await renderWithTasks()

      await user.type(input, '買い物{Enter}')

      expect(await screen.findByRole('alert')).toHaveTextContent('タスクの追加に失敗しました')
    })

    it.each([
      ['完了', 'すべて'],
      ['未完了', '未完了'],
    ])('「%s」タブで追加すると、「%s」タブで追加したタスクが見える', async (before, after) => {
      const user = userEvent.setup()
      vi.mocked(taskRepository.createTask).mockResolvedValue({ id: 2, title: '買い物', done: false })
      const input = await renderWithTasks()
      await user.click(screen.getByRole('tab', { name: before }))

      await user.type(input, '買い物{Enter}')

      expect(await screen.findByRole('checkbox', { name: '買い物' })).toBeInTheDocument()
      expect(screen.getByRole('tab', { name: after })).toHaveAttribute('aria-selected', 'true')
    })
  })
})
