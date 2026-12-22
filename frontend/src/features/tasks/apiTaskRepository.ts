import { requestJson } from '../api/requestJson'
import type { Task } from './task'
import type { TaskRepository } from './taskRepository'

// サーバーから返ってきた値が、タスクの形になっているか確かめる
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

// TaskRepository の中身。サーバーの API と通信する
export const apiTaskRepository: TaskRepository = {
  async fetchTasks() {
    const data = await requestJson(
      '/api/tasks',
      { method: 'GET' },
      'タスクの読み込みに失敗しました',
    )
    if (!Array.isArray(data) || !data.every(isTask)) {
      throw new Error('サーバーから予期しない応答がありました')
    }
    return data
  },

  async createTask(title) {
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

  async updateTask({ id, title, done }) {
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

  async deleteTask(id) {
    await requestJson(`/api/tasks/${id}`, { method: 'DELETE' }, 'タスクの削除に失敗しました')
  },
}
