import { useState } from 'react'
import type { KeyboardEvent } from 'react'
import type { Task } from './task'
import { useTasks } from './useTasks'

// タスク画面（今動くのは一覧の読み込みとタスクの追加だけ。タブの切り替え・完了の切り替え・編集・削除はまだない）
// データの読み書きは useTasks → TaskRepository → /api/tasks（開発中は MSW の偽のAPI）の順に行う
// スマホ幅（767px 以下）での変更には max-md:（画面幅 768px 未満のときだけ効く）を付けている

// 絞り込みタブの表示名
const tabLabels = ['すべて', '未完了', '完了']

// キーボード操作でフォーカスが当たったときに出す輪
const focusRing =
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent'

export function TasksPage() {
  // タスクの一覧・読み込み中かどうか・読み込みエラー・追加する関数
  const { tasks, isLoading, loadError, addTask } = useTasks()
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
    } catch (error) {
      setAddError(error instanceof Error ? error.message : 'タスクの追加に失敗しました')
    } finally {
      // 成功・失敗のどちらでも、通信が終わったら次の追加をできるようにする
      setIsAdding(false)
    }
  }

  // 今は「すべて」タブが選ばれている状態で表示する
  const selectedTab = 'すべて'
  // 編集中の見た目を確認するため、2件目（牛乳と卵を買う）を編集中として表示する。
  // 編集中の行をなくしたいときは null にする
  const editingTaskId: string | null = '2'

  return (
    // 1カラム。最大幅 640px で中央寄せ。余白は PC 24px 20px、スマホ 12px 14px
    <main className="mx-auto max-w-[640px] px-5 py-6 max-md:px-[14px] max-md:py-3">
      <h1 className="text-[22px] font-bold">マイタスク</h1>

      {/* ===== タブ ===== */}
      {/* role="tablist" / role="tab" / aria-selected：タブであることと、どれが選ばれているかを読み上げソフトに伝える。
          下に枠線を引き、選択中のタブだけ 2px の下線で示す（-mb-px で下線を枠線に重ねる） */}
      <div role="tablist" aria-label="タスクの絞り込み" className="border-line mt-3 flex border-b">
        {tabLabels.map((label) => {
          const isSelected = label === selectedTab
          return (
            <button
              key={label}
              type="button"
              role="tab"
              aria-selected={isSelected}
              className={`-mb-px border-b-2 px-3 py-2 text-sm ${focusRing} ${
                isSelected ? 'border-text-main text-text-main font-medium' : 'text-text-sub border-transparent'
              }`}
            >
              {label}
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

        {/* 一覧の部分：読み込み中 → 「読み込み中…」、失敗 → エラーメッセージ、成功 → タスク一覧 */}
        {isLoading ? (
          <p className="text-text-sub px-4 py-3 text-sm">読み込み中…</p>
        ) : loadError ? (
          <p role="alert" className="text-error px-4 py-3 text-sm">
            ⚠ {loadError}
          </p>
        ) : (
          // タスク一覧。divide-y：行と行の間にだけ枠線を引く
          <ul className="divide-line divide-y">
            {tasks.map((task) => (
              <TaskRow key={task.id} task={task} isEditing={task.id === editingTaskId} />
            ))}
          </ul>
        )}
      </div>
    </main>
  )
}

type TaskRowProps = {
  task: Task
  // 編集中（タスク名が入力欄になっている状態）かどうか
  isEditing: boolean
}

// タスク一覧の1行
// - ふだん：チェックボックス → タスク名 → 編集ボタン → 削除ボタン
// - 編集中：チェックボックス → タスク名の入力欄（Enter で保存、Esc で取り消し。動きはまだない）
function TaskRow({ task, isEditing }: TaskRowProps) {
  // defaultChecked：最初の状態だけ決める書き方（動きを付けるときに useState で管理する形に変える）
  const checkbox = (
    <input
      type="checkbox"
      defaultChecked={task.done}
      aria-label={isEditing ? task.title : undefined}
      className={`accent-accent size-[18px] shrink-0 ${focusRing}`}
    />
  )

  if (isEditing) {
    return (
      <li className="flex items-center gap-3 px-4 py-2">
        {checkbox}
        {/* タスク名の入力欄。今のタスク名を最初から入れておく */}
        <input
          type="text"
          aria-label="タスク名を編集"
          defaultValue={task.title}
          className={`border-line min-w-0 flex-1 rounded-md border px-2 py-1 text-[15px] ${focusRing}`}
        />
      </li>
    )
  }

  return (
    // group：子の要素が「この行にカーソルが乗ったか」「行の中にフォーカスがあるか」を使えるようにする目印
    <li className="group flex items-center gap-1 pr-2">
      {/* label で包むと、タスク名をクリックしてもチェックボックスが切り替わる。
          ボタンを label の中に入れると押したときの動きがややこしくなるので、ボタンは label の外に置く */}
      <label className="flex min-w-0 flex-1 cursor-pointer items-center gap-3 py-3 pl-4">
        {checkbox}
        {/* 完了したタスクは取り消し線＋グレー文字。長い名前は折り返す */}
        <span
          className={`min-w-0 text-[15px] break-words ${
            task.done ? 'text-text-sub line-through' : ''
          }`}
        >
          {task.title}
        </span>
      </label>

      {/* 編集・削除ボタン：
          - スマホなど、カーソルを乗せられない端末では常に表示する
          - カーソルを乗せられる端末（hover:hover）では普段は透明にし、
            行にカーソルを乗せたときか、行の中にキーボードでフォーカスがあるときだけ表示する */}
      <div className="flex shrink-0 group-focus-within:opacity-100 group-hover:opacity-100 [@media(hover:hover)]:opacity-0">
        <button
          type="button"
          aria-label={`「${task.title}」を編集`}
          className={`text-text-sub hover:text-text-main rounded-md p-1.5 ${focusRing}`}
        >
          <PencilIcon />
        </button>
        <button
          type="button"
          aria-label={`「${task.title}」を削除`}
          className={`text-text-sub hover:text-text-main rounded-md p-1.5 ${focusRing}`}
        >
          <TrashIcon />
        </button>
      </div>
    </li>
  )
}

// ===== アイコン（SVG で描く。aria-hidden で読み上げの対象から外す） =====

// 鉛筆のアイコン（編集）
function PencilIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" className="size-[18px]" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
      <path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z" />
    </svg>
  )
}

// ゴミ箱のアイコン（削除）
function TrashIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" className="size-[18px]" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
      <path d="M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3" />
    </svg>
  )
}
