import { useState } from 'react'
import type { KeyboardEvent } from 'react'
import type { Task } from './task'
import { TaskRow } from './TaskRow'
import { useTasks } from './useTasks'

// タスク画面（一覧の読み込み・追加・編集・完了の切り替え・削除・タブでの絞り込みができる）
// データの読み書きは useTasks → TaskRepository → /api/tasks の順に行う
// スマホ幅（767px 以下）での変更には max-md:（画面幅 768px 未満のときだけ効く）を付けている

// 絞り込みの種類。all：すべて、active：未完了、done：完了
type TaskFilter = 'all' | 'active' | 'done'

// 絞り込みタブの一覧（表示名と、表示するタスクが0件のときのメッセージ）
const tabs: { filter: TaskFilter; label: string; emptyMessage: string }[] = [
  {
    filter: 'all',
    label: 'すべて',
    emptyMessage: 'タスクはまだありません。上の入力欄から追加できます',
  },
  { filter: 'active', label: '未完了', emptyMessage: '未完了のタスクはありません' },
  { filter: 'done', label: '完了', emptyMessage: '完了したタスクはありません' },
]

// そのタスクを、選んでいるタブに表示するかどうか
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

// キーボード操作でフォーカスが当たったときに出す輪
const focusRing =
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent'

export function TasksPage() {
  // タスクの一覧・読み込み中かどうか・読み込みエラー・追加・更新・削除する関数
  const { tasks, isLoading, loadError, addTask, updateTask, removeTask } = useTasks()
  // 選んでいるタブ
  const [filter, setFilter] = useState<TaskFilter>('all')
  // 追加の入力欄に入力中の文字
  const [newTitle, setNewTitle] = useState('')
  // 追加の通信中かどうか（通信中に Enter を連打しても、二重に追加しないため）
  const [isAdding, setIsAdding] = useState(false)
  // 追加に失敗したときのメッセージ（失敗していなければ null）
  const [addError, setAddError] = useState<string | null>(null)

  // 入力欄でキーが押されたときの処理：Enter でタスクを追加する
  const handleNewTitleKeyDown = async (e: KeyboardEvent<HTMLInputElement>) => {
    if (e.key !== 'Enter') {
      return
    }
    // 日本語入力で漢字に変換中の Enter（変換の確定）では追加しない。
    // isComposing：変換中なら true。keyCode 229 は、Safari で変換確定の Enter を見分けるための値
    if (e.nativeEvent.isComposing || e.keyCode === 229) {
      return
    }

    // 前後の空白を取り除き、空文字なら追加しない
    const title = newTitle.trim()
    if (title === '' || isAdding) {
      return
    }

    setIsAdding(true)
    // 前回のエラーメッセージを消してから送信する
    setAddError(null)
    try {
      await addTask(title)
      // 追加できたら入力欄を空にする（失敗したときは、入力し直さずに済むよう残しておく）
      setNewTitle('')
      // 追加したタスクは未完了なので「完了」タブには出ない。追加できたことがわかるように「すべて」へ切り替える
      setFilter((current) => (current === 'done' ? 'all' : current))
    } catch (error) {
      setAddError(error instanceof Error ? error.message : 'タスクの追加に失敗しました')
    } finally {
      // 成功・失敗のどちらでも、通信が終わったら次の追加をできるようにする
      setIsAdding(false)
    }
  }

  // 表示するタスク。tasks と filter から毎回計算できるので、別の state には入れない
  const visibleTasks = tasks.filter((task) => matchesFilter(task, filter))
  const emptyMessage = tabs.find((tab) => tab.filter === filter)?.emptyMessage

  return (
    // 1カラム。最大幅 640px で中央寄せ。余白は PC 24px 20px、スマホ 12px 14px
    <main className="mx-auto max-w-[640px] px-5 py-6 max-md:px-[14px] max-md:py-3">
      <h1 className="text-[22px] font-bold">マイタスク</h1>

      {/* ===== タブ ===== */}
      {/* role="tablist" / role="tab" / aria-selected：タブであることと、どれが選ばれているかを読み上げソフトに伝える。
          下に枠線を引き、選択中のタブだけ 2px の下線で示す（-mb-px で下線を枠線に重ねる） */}
      <div role="tablist" aria-label="タスクの絞り込み" className="border-line mt-3 flex border-b">
        {tabs.map((tab) => {
          const isSelected = tab.filter === filter
          return (
            <button
              key={tab.filter}
              type="button"
              role="tab"
              aria-selected={isSelected}
              onClick={() => setFilter(tab.filter)}
              className={`-mb-px border-b-2 px-3 py-2 text-sm ${focusRing} ${
                isSelected ? 'border-text-main text-text-main font-medium' : 'text-text-sub border-transparent'
              }`}
            >
              {tab.label}
            </button>
          )
        })}
      </div>

      {/* ===== タスクリスト（角丸 12px、枠線付き） ===== */}
      {/* overflow-hidden：中身が角丸からはみ出さないようにする */}
      <div className="border-line mt-4 overflow-hidden rounded-xl border">
        {/* 先頭：タスク追加の入力欄。入力した文字は newTitle に覚えておく */}
        <input
          type="text"
          aria-label="新しいタスク"
          placeholder="タスクを追加してEnter"
          value={newTitle}
          onChange={(e) => setNewTitle(e.target.value)}
          onKeyDown={handleNewTitleKeyDown}
          className="border-line placeholder:text-text-sub block w-full border-b px-4 py-3 text-[15px] focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-accent"
        />

        {/* 追加に失敗したときのメッセージ（失敗したときだけ表示）。
            role="alert" で、画面読み上げソフトにもエラーが出たことを伝える */}
        {addError && (
          <p role="alert" className="text-error border-line border-b px-4 py-2 text-[13px]">
            ⚠ {addError}
          </p>
        )}

        {/* 一覧の部分：読み込み中 → 「読み込み中…」、失敗 → エラーメッセージ、0件 → 0件のメッセージ、それ以外 → タスク一覧 */}
        {isLoading ? (
          <p className="text-text-sub px-4 py-3 text-sm">読み込み中…</p>
        ) : loadError ? (
          <p role="alert" className="text-error px-4 py-3 text-sm">
            ⚠ {loadError}
          </p>
        ) : visibleTasks.length === 0 ? (
          <p className="text-text-sub px-4 py-3 text-sm">{emptyMessage}</p>
        ) : (
          // タスク一覧。divide-y：行と行の間にだけ枠線を引く
          <ul className="divide-line divide-y">
            {visibleTasks.map((task) => (
              <TaskRow key={task.id} task={task} onUpdate={updateTask} onRemove={removeTask} />
            ))}
          </ul>
        )}
      </div>
    </main>
  )
}
