import { useState } from 'react'
import type { KeyboardEvent } from 'react'
import type { Task } from './task'
import { TaskRow } from './TaskRow'
import { useTasks } from './useTasks'

// all：すべて、active：未完了、done：完了
type TaskFilter = 'all' | 'active' | 'done'

const filterTabs: { filter: TaskFilter; label: string; emptyMessage: string }[] = [
  {
    filter: 'all',
    label: 'すべて',
    emptyMessage: 'タスクはまだありません。上の入力欄から追加できます',
  },
  { filter: 'active', label: '未完了', emptyMessage: '未完了のタスクはありません' },
  { filter: 'done', label: '完了', emptyMessage: '完了したタスクはありません' },
]

// タスクが、選んだ絞り込みに当てはまるかどうかを返す
function matchesFilter(task: Task, filter: TaskFilter): boolean {
  switch (filter) {
    case 'all':
      return true
    case 'active':
      return !task.done
    case 'done':
      return task.done
  }
}

const focusRingClass =
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent'

// タスク画面。タスクの一覧を表示し、追加・編集・完了の切り替え・削除・絞り込みができる
export function TasksPage() {
  const { tasks, isLoading, loadErrorMessage, addTask, updateTask, deleteTask } = useTasks()
  const [selectedFilter, setSelectedFilter] = useState<TaskFilter>('all')
  const [newTaskTitle, setNewTaskTitle] = useState('')
  const [isAdding, setIsAdding] = useState(false)
  const [addErrorMessage, setAddErrorMessage] = useState<string | null>(null)

  const visibleTasks = tasks.filter((task) => matchesFilter(task, selectedFilter))
  const emptyMessage = filterTabs.find((tab) => tab.filter === selectedFilter)?.emptyMessage

  // 入力欄のタスクを追加する。失敗したときは、入力し直さずに済むように入力を残す
  const addNewTask = async () => {
    const title = newTaskTitle.trim()
    if (title === '' || isAdding) {
      return
    }

    setIsAdding(true)
    setAddErrorMessage(null)
    try {
      await addTask(title)
      setNewTaskTitle('')
      // 追加したタスクは未完了で「完了」タブには出ないので、見えるように「すべて」へ切り替える
      setSelectedFilter((currentFilter) => (currentFilter === 'done' ? 'all' : currentFilter))
    } catch (error) {
      setAddErrorMessage(error instanceof Error ? error.message : 'タスクの追加に失敗しました')
    } finally {
      setIsAdding(false)
    }
  }

  // 追加の入力欄で Enter が押されたら、タスクを追加する
  const handleNewTaskKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    // 日本語の変換を確定する Enter などには反応しない（229 は、Safari で変換中だと見分けるための値）
    if (event.nativeEvent.isComposing || event.keyCode === 229) {
      return
    }
    if (event.key === 'Enter') {
      void addNewTask()
    }
  }

  return (
    <main className="mx-auto max-w-[640px] px-5 py-6 max-md:px-[14px] max-md:py-3">
      <h1 className="text-[22px] font-bold">マイタスク</h1>

      <div role="tablist" aria-label="タスクの絞り込み" className="border-line mt-3 flex border-b">
        {filterTabs.map((tab) => {
          const isSelected = tab.filter === selectedFilter
          return (
            <button
              key={tab.filter}
              type="button"
              role="tab"
              aria-selected={isSelected}
              onClick={() => setSelectedFilter(tab.filter)}
              className={`-mb-px border-b-2 px-3 py-2 text-sm ${focusRingClass} ${
                isSelected ? 'border-text-main text-text-main font-medium' : 'text-text-sub border-transparent'
              }`}
            >
              {tab.label}
            </button>
          )
        })}
      </div>

      <div className="border-line mt-4 overflow-hidden rounded-xl border">
        <input
          type="text"
          aria-label="新しいタスク"
          placeholder="タスクを追加してEnter"
          value={newTaskTitle}
          onChange={(event) => setNewTaskTitle(event.target.value)}
          onKeyDown={handleNewTaskKeyDown}
          className="border-line placeholder:text-text-sub block w-full border-b px-4 py-3 text-[15px] focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-accent"
        />

        {addErrorMessage && (
          <p role="alert" className="text-error border-line border-b px-4 py-2 text-[13px]">
            ⚠ {addErrorMessage}
          </p>
        )}

        {isLoading ? (
          <p className="text-text-sub px-4 py-3 text-sm">読み込み中…</p>
        ) : loadErrorMessage ? (
          <p role="alert" className="text-error px-4 py-3 text-sm">
            ⚠ {loadErrorMessage}
          </p>
        ) : visibleTasks.length === 0 ? (
          <p className="text-text-sub px-4 py-3 text-sm">{emptyMessage}</p>
        ) : (
          <ul className="divide-line divide-y">
            {visibleTasks.map((task) => (
              <TaskRow key={task.id} task={task} onUpdate={updateTask} onDelete={deleteTask} />
            ))}
          </ul>
        )}
      </div>
    </main>
  )
}
