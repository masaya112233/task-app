import { apiTaskRepository } from './apiTaskRepository'
import type { Task } from './task'

// タスクのデータの読み書き。どの関数も、失敗したらエラーを投げる
export interface TaskRepository {
  // タスクの一覧を取得する（新しいものが先頭）
  fetchTasks(): Promise<Task[]>
  // タスクを追加し、ID の付いたタスクを返す
  createTask(title: string): Promise<Task>
  // タスク名と完了状態を更新し、更新後のタスクを返す
  updateTask(task: Task): Promise<Task>
  // タスクを削除する
  deleteTask(id: number): Promise<void>
}

export const taskRepository: TaskRepository = apiTaskRepository
