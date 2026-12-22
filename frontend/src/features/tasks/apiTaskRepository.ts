import { requestJson } from '../api/requestJson'
import type { Task } from './task'
import type { TaskRepository } from './taskRepository'

// サーバーから返ってきた値が Task の形になっているか確かめる
function isTask(value: unknown): value is Task {
  return (
    typeof value === 'object' &&
    value !== null &&
    'id' in value &&
    typeof value.id === 'number' &&
    'title' in value &&
    typeof value.title === 'string' &&
    'done' in value &&
    typeof value.done === 'boolean'
  )
}

// タスクの窓口の API 版（/api/tasks にリクエストを送る）
export const apiTaskRepository: TaskRepository = {
  async list() {
    const data = await requestJson(
      '/api/tasks',
      { method: 'GET' },
      'タスクの読み込みに失敗しました',
    )
    // 配列で、中身が全部 Task の形になっているか確かめる
    if (!Array.isArray(data) || !data.every(isTask)) {
      throw new Error('サーバーから予期しない応答がありました')
    }
    return data
  },

  async create(title) {
    const data = await requestJson(
      '/api/tasks',
      {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ title }),
      },
      'タスクの追加に失敗しました',
    )
    if (!isTask(data)) {
      throw new Error('サーバーから予期しない応答がありました')
    }
    return data
  },

  async update({ id, title, done }) {
    const data = await requestJson(
      `/api/tasks/${id}`,
      {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ title, done }),
      },
      'タスクの更新に失敗しました',
    )
    if (!isTask(data)) {
      throw new Error('サーバーから予期しない応答がありました')
    }
    return data
  },

  async remove(id) {
    // 成功すると 204（返す中身なし）が返るので、返ってきた値は使わない
    await requestJson(`/api/tasks/${id}`, { method: 'DELETE' }, 'タスクの削除に失敗しました')
  },
}
