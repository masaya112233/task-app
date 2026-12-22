import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import type { Task } from './task'
import { TaskRow } from './TaskRow'

const onUpdate = vi.fn<(task: Task) => Promise<void>>()
const onRemove = vi.fn<(id: number) => Promise<void>>()

const activeTask: Task = { id: 1, title: '買い物', done: false }

function renderRow(task: Task = activeTask) {
  render(
    <ul>
      <TaskRow task={task} onUpdate={onUpdate} onRemove={onRemove} />
    </ul>,
  )
  return userEvent.setup()
}

const getEditButton = () => screen.getByRole('button', { name: '「買い物」を編集' })
const getDeleteButton = () => screen.getByRole('button', { name: '「買い物」を削除' })
const getTitleInput = () => screen.getByLabelText('タスク名を編集')

describe('TaskRow', () => {
  beforeEach(() => {
    onUpdate.mockReset().mockResolvedValue()
    onRemove.mockReset().mockResolvedValue()
  })

  describe('完了の切り替え', () => {
    it.each([
      ['未完了なら完了', false],
      ['完了なら未完了', true],
    ])('%sにして保存する', async (_name, done) => {
      const user = renderRow({ ...activeTask, done })

      await user.click(screen.getByRole('checkbox', { name: '買い物' }))

      expect(onUpdate).toHaveBeenCalledExactlyOnceWith({ ...activeTask, done: !done })
    })

    it('失敗したらエラーを表示し、チェックは元のままにする', async () => {
      onUpdate.mockRejectedValue(new Error('サーバーに接続できませんでした'))
      const user = renderRow()

      await user.click(screen.getByRole('checkbox', { name: '買い物' }))

      expect(await screen.findByRole('alert')).toHaveTextContent('サーバーに接続できませんでした')
      expect(screen.getByRole('checkbox', { name: '買い物' })).not.toBeChecked()
    })

    it('通信中にもう一度押しても、二重に送らない', async () => {
      // 終わらない通信にして、通信中の状態を保つ
      onUpdate.mockReturnValue(new Promise(() => {}))
      const user = renderRow()

      await user.click(screen.getByRole('checkbox', { name: '買い物' }))
      await user.click(screen.getByRole('checkbox', { name: '買い物' }))

      expect(onUpdate).toHaveBeenCalledTimes(1)
      expect(getEditButton()).toBeDisabled()
      expect(getDeleteButton()).toBeDisabled()
    })
  })

  describe('編集', () => {
    it('編集を始めると、今のタスク名が入った入力欄にフォーカスが移る', async () => {
      const user = renderRow()

      await user.click(getEditButton())

      expect(getTitleInput()).toHaveValue('買い物')
      expect(getTitleInput()).toHaveFocus()
    })

    it('「保存」を押すと、前後の空白を除いて保存し、編集を終える', async () => {
      const user = renderRow()
      await user.click(getEditButton())
      await user.clear(getTitleInput())
      await user.type(getTitleInput(), '  掃除  ')

      await user.click(screen.getByRole('button', { name: '保存' }))

      expect(onUpdate).toHaveBeenCalledExactlyOnceWith({ ...activeTask, title: '掃除' })
      expect(screen.queryByLabelText('タスク名を編集')).not.toBeInTheDocument()
      expect(getEditButton()).toHaveFocus()
    })

    it('Enterでも保存できる', async () => {
      const user = renderRow()
      await user.click(getEditButton())

      await user.type(getTitleInput(), 'メモ{Enter}')

      expect(onUpdate).toHaveBeenCalledExactlyOnceWith({ ...activeTask, title: '買い物メモ' })
    })

    it('完了したタスクを編集しても、完了のままになる', async () => {
      const user = renderRow({ ...activeTask, done: true })
      await user.click(getEditButton())

      await user.type(getTitleInput(), 'メモ{Enter}')

      expect(onUpdate).toHaveBeenCalledWith({ id: 1, title: '買い物メモ', done: true })
    })

    // Safari は isComposing ではなく、keyCode 229 で変換中だとわかる
    it.each([
      ['isComposingがtrue', { isComposing: true }],
      ['keyCodeが229', { keyCode: 229 }],
    ])('日本語の変換中（%s）は、EnterやEscを押しても何もしない', async (_name, composing) => {
      const user = renderRow()
      await user.click(getEditButton())
      await user.type(getTitleInput(), 'メモ')

      fireEvent.keyDown(getTitleInput(), { key: 'Enter', ...composing })
      fireEvent.keyDown(getTitleInput(), { key: 'Escape', ...composing })

      expect(onUpdate).not.toHaveBeenCalled()
      expect(getTitleInput()).toHaveValue('買い物メモ')
    })

    it.each(['', '   '])('空欄（"%s"）ならエラーを表示し、保存しない', async (title) => {
      const user = renderRow()
      await user.click(getEditButton())
      await user.clear(getTitleInput())

      await user.type(getTitleInput(), `${title}{Enter}`)

      expect(screen.getByRole('alert')).toHaveTextContent('タスク名を入力してください')
      expect(onUpdate).not.toHaveBeenCalled()
      expect(getTitleInput()).toBeInTheDocument()
    })

    // 本体の不具合で今は失敗する（同じ Enter が編集ボタンも押し、編集がまた始まる）。直したら .fails を外す
    it.fails('変わっていなければ、通信せずに編集を終える', async () => {
      const user = renderRow()
      await user.click(getEditButton())

      await user.type(getTitleInput(), '  {Enter}')

      expect(onUpdate).not.toHaveBeenCalled()
      expect(screen.queryByLabelText('タスク名を編集')).not.toBeInTheDocument()
    })

    it('「取消」を押すと保存せずに終わり、次の編集には残らない', async () => {
      const user = renderRow()
      await user.click(getEditButton())
      await user.type(getTitleInput(), 'メモ')

      await user.click(screen.getByRole('button', { name: '取消' }))

      expect(onUpdate).not.toHaveBeenCalled()
      expect(screen.getByRole('checkbox', { name: '買い物' })).toBeInTheDocument()
      expect(getEditButton()).toHaveFocus()

      await user.click(getEditButton())
      expect(getTitleInput()).toHaveValue('買い物')
    })

    it('Escでも取り消せて、出ていたエラーも消える', async () => {
      const user = renderRow()
      await user.click(getEditButton())
      await user.clear(getTitleInput())
      await user.type(getTitleInput(), '{Enter}')
      expect(screen.getByRole('alert')).toBeInTheDocument()

      await user.type(getTitleInput(), '{Escape}')

      expect(screen.queryByLabelText('タスク名を編集')).not.toBeInTheDocument()
      expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    })

    it('失敗したらエラーを表示し、入力した内容を残して編集を続けられる', async () => {
      onUpdate.mockRejectedValueOnce(new Error('タスクが見つかりません'))
      const user = renderRow()
      await user.click(getEditButton())
      await user.type(getTitleInput(), 'メモ{Enter}')

      expect(await screen.findByRole('alert')).toHaveTextContent('タスクが見つかりません')
      expect(getTitleInput()).toHaveValue('買い物メモ')

      // もう一度保存して成功すると、エラーが消えて編集が終わる
      await user.click(screen.getByRole('button', { name: '保存' }))
      expect(screen.queryByRole('alert')).not.toBeInTheDocument()
      expect(screen.queryByLabelText('タスク名を編集')).not.toBeInTheDocument()
    })

    it('Error以外で失敗したら、決まったメッセージを表示する', async () => {
      onUpdate.mockRejectedValue('不明なエラー')
      const user = renderRow()

      await user.click(screen.getByRole('checkbox', { name: '買い物' }))

      expect(await screen.findByRole('alert')).toHaveTextContent('タスクの更新に失敗しました')
    })

    it('通信中は、二重に保存も取消もできない', async () => {
      onUpdate.mockReturnValue(new Promise(() => {}))
      const user = renderRow()
      await user.click(getEditButton())

      await user.type(getTitleInput(), 'メモ{Enter}{Enter}{Escape}')

      expect(onUpdate).toHaveBeenCalledTimes(1)
      expect(getTitleInput()).toBeInTheDocument()
      expect(screen.getByRole('button', { name: '保存' })).toBeDisabled()
      expect(screen.getByRole('button', { name: '取消' })).toBeDisabled()
    })
  })

  describe('削除', () => {
    it('確認を出し、間違えて消さないように「取消」にフォーカスを合わせる', async () => {
      const user = renderRow()

      await user.click(getDeleteButton())

      expect(screen.getByText('「買い物」を削除しますか？')).toBeInTheDocument()
      expect(screen.getByRole('button', { name: '取消' })).toHaveFocus()
      expect(onRemove).not.toHaveBeenCalled()
    })

    it('確認の「削除」を押すと、そのタスクを削除する', async () => {
      const user = renderRow()
      await user.click(getDeleteButton())

      await user.click(screen.getByRole('button', { name: '削除' }))

      expect(onRemove).toHaveBeenCalledExactlyOnceWith(1)
    })

    it.each([
      ['「取消」ボタン', '{Enter}'],
      ['Esc', '{Escape}'],
    ])('%sでやめると、削除せずに元の表示に戻る', async (_name, key) => {
      const user = renderRow()
      await user.click(getDeleteButton())

      // フォーカスは「取消」にあるので、Enter は「取消」を押したことになる
      await user.keyboard(key)

      expect(onRemove).not.toHaveBeenCalled()
      expect(screen.getByRole('checkbox', { name: '買い物' })).toBeInTheDocument()
      expect(getDeleteButton()).toHaveFocus()
    })

    it.each([
      ['Error', new Error('タスクが見つかりません'), 'タスクが見つかりません'],
      ['Error以外', '不明なエラー', 'タスクの削除に失敗しました'],
    ])('失敗（%s）したらエラーを表示し、確認の表示を残す', async (_name, error, message) => {
      onRemove.mockRejectedValue(error)
      const user = renderRow()
      await user.click(getDeleteButton())

      await user.click(screen.getByRole('button', { name: '削除' }))

      expect(await screen.findByRole('alert')).toHaveTextContent(message)
      expect(screen.getByText('「買い物」を削除しますか？')).toBeInTheDocument()
    })

    it('通信中は、二重に削除も取消もできない', async () => {
      onRemove.mockReturnValue(new Promise(() => {}))
      const user = renderRow()
      await user.click(getDeleteButton())

      await user.dblClick(screen.getByRole('button', { name: '削除' }))
      fireEvent.keyDown(screen.getByRole('group'), { key: 'Escape' })

      expect(onRemove).toHaveBeenCalledTimes(1)
      expect(screen.getByRole('button', { name: '削除' })).toBeDisabled()
      expect(screen.getByRole('button', { name: '取消' })).toBeDisabled()
    })
  })
})
