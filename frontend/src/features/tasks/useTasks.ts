import { useEffect, useState } from 'react'
import { toDisplayMessage } from '../api/toDisplayMessage'
import type { Task } from './task'
import { taskRepository } from './taskRepository'

// タスクの一覧と、追加・更新・削除をする関数を画面に渡すカスタムフック。
// 追加・更新・削除に失敗したときは、エラーをそのまま投げる
export function useTasks() {
  const [tasks, setTasks] = useState<Task[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [loadErrorMessage, setLoadErrorMessage] = useState<string | null>(null)

  useEffect(() => {
    // 画面が閉じられた後に結果が届いても、state を変えないようにする
    let isCancelled = false

    // タスクの一覧を読み込む
    const loadTasks = async () => {
      try {
        const loadedTasks = await taskRepository.fetchTasks()
        if (!isCancelled) {
          setTasks(loadedTasks)
        }
      } catch (error) {
        if (!isCancelled) {
          setLoadErrorMessage(toDisplayMessage(error, 'タスクの読み込みに失敗しました'))
        }
      } finally {
        if (!isCancelled) {
          setIsLoading(false)
        }
      }
    }

    void loadTasks()
    return () => {
      isCancelled = true
    }
  }, [])

  // タスクを追加し、一覧の先頭に入れる
  const addTask = async (title: string) => {
    const createdTask = await taskRepository.createTask(title)
    setTasks((currentTasks) => [createdTask, ...currentTasks])
  }

  // タスクを更新し、一覧の中の同じタスクを入れ替える
  const updateTask = async (task: Task) => {
    const updatedTask = await taskRepository.updateTask(task)
    setTasks((currentTasks) =>
      currentTasks.map((currentTask) =>
        currentTask.id === updatedTask.id ? updatedTask : currentTask,
      ),
    )
  }

  // タスクを削除し、一覧から取り除く
  const deleteTask = async (id: number) => {
    await taskRepository.deleteTask(id)
    setTasks((currentTasks) => currentTasks.filter((task) => task.id !== id))
  }

  return { tasks, isLoading, loadErrorMessage, addTask, updateTask, deleteTask }
}
