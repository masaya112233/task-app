import { useEffect, useState } from 'react'
import type { Task } from './task'
import { taskRepository } from './taskRepository'

// タスクの一覧の読み込み・追加・更新・削除をまとめたカスタムフック。
// 画面（TasksPage）は「何を表示するか」だけに集中し、データの出し入れはここで行う
export function useTasks() {
  // タスクの一覧（読み込むまでは空）
  const [tasks, setTasks] = useState<Task[]>([])
  // 一覧を読み込み中かどうか
  const [isLoading, setIsLoading] = useState(true)
  // 一覧の読み込みに失敗したときのメッセージ（失敗していなければ null）
  const [loadError, setLoadError] = useState<string | null>(null)

  // 画面が表示されたときに 1 回だけ、一覧を読み込む
  useEffect(() => {
    // 画面が閉じられた後に結果が届いたら、state を変えないための目印
    let ignore = false

    taskRepository
      .list()
      .then((loaded) => {
        if (!ignore) {
          setTasks(loaded)
        }
      })
      .catch((error: unknown) => {
        if (!ignore) {
          setLoadError(
            error instanceof Error ? error.message : 'タスクの読み込みに失敗しました',
          )
        }
      })
      .finally(() => {
        if (!ignore) {
          setIsLoading(false)
        }
      })

    // 後片付け：画面が閉じられたら目印を立てる
    return () => {
      ignore = true
    }
  }, [])

  // タスクを追加する。成功したら一覧の先頭に入れる。
  // 失敗したらエラーをそのまま投げるので、呼び出した画面側でメッセージを出す
  const addTask = async (title: string) => {
    const created = await taskRepository.create(title)
    setTasks((current) => [created, ...current])
  }

  // タスクのタイトルや完了状態を更新する。成功したら、一覧の中の同じ id のタスクだけを入れ替える。
  // 失敗したらエラーをそのまま投げる
  const updateTask = async (task: Task) => {
    const updated = await taskRepository.update(task)
    setTasks((current) => current.map((t) => (t.id === updated.id ? updated : t)))
  }

  // タスクを削除する。成功したら、一覧からその id のタスクだけを取り除く。
  // 失敗したらエラーをそのまま投げる
  const removeTask = async (id: number) => {
    await taskRepository.remove(id)
    setTasks((current) => current.filter((t) => t.id !== id))
  }

  return { tasks, isLoading, loadError, addTask, updateTask, removeTask }
}
