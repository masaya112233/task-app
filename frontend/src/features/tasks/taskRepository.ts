import { apiTaskRepository } from './apiTaskRepository'
import type { Task } from './task'

// タスクの読み書きの窓口（どんな関数があるかの約束）。
// 画面はこの約束だけを使い、中身（API版など）が何かは気にしない
export interface TaskRepository {
  // タスクの一覧を取得する（新しいものが先頭）。失敗したらエラーを投げる
  list(): Promise<Task[]>
  // タスクを追加する。成功したら追加されたタスク（ID 付き）を返し、失敗したらエラーを投げる
  create(title: string): Promise<Task>
  // タスクのタイトルと完了状態を更新する。成功したら更新後のタスクを返し、失敗したらエラーを投げる
  update(task: Task): Promise<Task>
  // タスクを削除する（元に戻せない）。失敗したらエラーを投げる
  remove(id: number): Promise<void>
}

// アプリで実際に使う中身。差し替えるときはここだけを変える
export const taskRepository: TaskRepository = apiTaskRepository
