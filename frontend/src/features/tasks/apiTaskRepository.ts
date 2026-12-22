import { createJsonRequest } from '../api/createJsonRequest'
import { requestJson } from '../api/requestJson'
import { ensureExpectedData } from '../api/serverResponse'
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

// サーバーから返ってきた値が、タスクの一覧の形になっているか確かめる
function isTaskList(value: unknown): value is Task[] {
  return Array.isArray(value) && value.every(isTask)
}

// TaskRepository の中身。サーバーの API と通信する
export const apiTaskRepository: TaskRepository = {
  async fetchTasks() {
    const data = await requestJson(
      '/api/tasks',
      { method: 'GET' },
      'タスクの読み込みに失敗しました',
    )
    return ensureExpectedData(data, isTaskList)
  },

  async createTask(title) {
    const data = await requestJson(
      '/api/tasks',
      createJsonRequest('POST', { title }),
      'タスクの追加に失敗しました',
    )
    return ensureExpectedData(data, isTask)
  },

  async updateTask({ id, title, done }) {
    const data = await requestJson(
      `/api/tasks/${id}`,
      createJsonRequest('PUT', { title, done }),
      'タスクの更新に失敗しました',
    )
    return ensureExpectedData(data, isTask)
  },

  async deleteTask(id) {
    await requestJson(`/api/tasks/${id}`, { method: 'DELETE' }, 'タスクの削除に失敗しました')
  },
}
