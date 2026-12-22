import { beforeEach, describe, expect, it, vi } from 'vitest'
import { requestJson } from '../api/requestJson'
import { apiTaskRepository } from './apiTaskRepository'

vi.mock('../api/requestJson')

const task = { id: 1, title: '買い物', done: false }

// Task の形になっていない応答の例
const invalidTasks: [string, unknown][] = [
  ['null', null],
  ['文字列', 'タスク'],
  ['idがない', { title: '買い物', done: false }],
  ['idが文字列', { id: '1', title: '買い物', done: false }],
  ['titleがない', { id: 1, done: false }],
  ['titleが数字', { id: 1, title: 1, done: false }],
  ['doneがない', { id: 1, title: '買い物' }],
  ['doneが文字列', { id: 1, title: '買い物', done: 'false' }],
]

describe('apiTaskRepository', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  describe('fetchTasks', () => {
    it('タスクの一覧を返す', async () => {
      vi.mocked(requestJson).mockResolvedValue([task])

      expect(await apiTaskRepository.fetchTasks()).toEqual([task])
      expect(requestJson).toHaveBeenCalledWith(
        '/api/tasks',
        { method: 'GET' },
        'タスクの読み込みに失敗しました',
      )
    })

    it('0件なら、空の一覧を返す', async () => {
      vi.mocked(requestJson).mockResolvedValue([])

      expect(await apiTaskRepository.fetchTasks()).toEqual([])
    })

    it('応答が配列でなければ、例外を投げる', async () => {
      vi.mocked(requestJson).mockResolvedValue(task)

      await expect(apiTaskRepository.fetchTasks()).rejects.toThrow('サーバーから予期しない応答がありました')
    })

    it.each(invalidTasks)('1件でも形が違えば（%s）、例外を投げる', async (_name, invalid) => {
      vi.mocked(requestJson).mockResolvedValue([task, invalid])

      await expect(apiTaskRepository.fetchTasks()).rejects.toThrow('サーバーから予期しない応答がありました')
    })
  })

  describe('createTask', () => {
    it('タイトルを送り、追加されたタスクを返す', async () => {
      vi.mocked(requestJson).mockResolvedValue(task)

      expect(await apiTaskRepository.createTask('買い物')).toEqual(task)
      expect(requestJson).toHaveBeenCalledWith(
        '/api/tasks',
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ title: '買い物' }),
        },
        'タスクの追加に失敗しました',
      )
    })

    it('応答の形が違えば、例外を投げる', async () => {
      vi.mocked(requestJson).mockResolvedValue(null)

      await expect(apiTaskRepository.createTask('買い物')).rejects.toThrow(
        'サーバーから予期しない応答がありました',
      )
    })
  })

  describe('updateTask', () => {
    it('idはURLに、タイトルと完了状態は本文に入れて送り、更新後のタスクを返す', async () => {
      const updated = { id: 1, title: '掃除', done: true }
      vi.mocked(requestJson).mockResolvedValue(updated)

      expect(await apiTaskRepository.updateTask(updated)).toEqual(updated)
      expect(requestJson).toHaveBeenCalledWith(
        '/api/tasks/1',
        {
          method: 'PUT',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ title: '掃除', done: true }),
        },
        'タスクの更新に失敗しました',
      )
    })

    it('応答の形が違えば、例外を投げる', async () => {
      vi.mocked(requestJson).mockResolvedValue({})

      await expect(apiTaskRepository.updateTask(task)).rejects.toThrow(
        'サーバーから予期しない応答がありました',
      )
    })
  })

  describe('deleteTask', () => {
    it('idを指定して削除する', async () => {
      vi.mocked(requestJson).mockResolvedValue(null)

      await apiTaskRepository.deleteTask(1)

      expect(requestJson).toHaveBeenCalledWith(
        '/api/tasks/1',
        { method: 'DELETE' },
        'タスクの削除に失敗しました',
      )
    })
  })

  it('通信に失敗したら、その例外がそのまま伝わる', async () => {
    vi.mocked(requestJson).mockRejectedValue(new Error('サーバーに接続できませんでした'))

    await expect(apiTaskRepository.fetchTasks()).rejects.toThrow('サーバーに接続できませんでした')
    await expect(apiTaskRepository.createTask('買い物')).rejects.toThrow('サーバーに接続できませんでした')
    await expect(apiTaskRepository.updateTask(task)).rejects.toThrow('サーバーに接続できませんでした')
    await expect(apiTaskRepository.deleteTask(1)).rejects.toThrow('サーバーに接続できませんでした')
  })
})
