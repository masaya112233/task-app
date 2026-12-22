import { useEffect, useRef, useState } from 'react'
import type { KeyboardEvent } from 'react'
import type { Task } from './task'

// キーボード操作でフォーカスが当たったときに出す輪
const focusRing =
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent'

type TaskRowProps = {
  task: Task
  // タスクを更新する関数（失敗したらエラーを投げる）
  onUpdate: (task: Task) => Promise<void>
}

// タスク一覧の1行
// - ふだん：チェックボックス → タスク名 → 編集ボタン → 削除ボタン（削除の動きはまだない）
// - 編集中：チェックボックス → タスク名の入力欄 → 保存ボタン → 取消ボタン（Enter で保存、Esc で取消もできる）
export function TaskRow({ task, onUpdate }: TaskRowProps) {
  // 編集中（タスク名が入力欄になっている状態）かどうか
  const [isEditing, setIsEditing] = useState(false)
  // 編集の入力欄に入力中の文字
  const [draftTitle, setDraftTitle] = useState('')
  // 更新の通信中かどうか（連打しても、二重に送らないため）
  const [isSaving, setIsSaving] = useState(false)
  // 更新に失敗したときのメッセージ（失敗していなければ null）
  const [errorMessage, setErrorMessage] = useState<string | null>(null)

  const inputRef = useRef<HTMLInputElement>(null)
  const editButtonRef = useRef<HTMLButtonElement>(null)
  // 直前まで編集中だったかどうか（画面を開いただけのときに、編集ボタンへフォーカスを移さないため）
  const wasEditingRef = useRef(false)

  // 編集を始めたら入力欄へ、終わったら編集ボタンへフォーカスを移す（キーボードだけでも続けて操作できるように）
  useEffect(() => {
    if (isEditing) {
      inputRef.current?.focus()
    } else if (wasEditingRef.current) {
      editButtonRef.current?.focus()
    }
    wasEditingRef.current = isEditing
  }, [isEditing])

  // 更新を送る共通の処理。成功したら true、失敗したらメッセージを出して false を返す
  const save = async (updated: Task): Promise<boolean> => {
    setIsSaving(true)
    setErrorMessage(null)
    try {
      await onUpdate(updated)
      return true
    } catch (error) {
      setErrorMessage(error instanceof Error ? error.message : 'タスクの更新に失敗しました')
      return false
    } finally {
      setIsSaving(false)
    }
  }

  // チェックボックスを押したとき：完了と未完了を入れ替えて保存する
  const handleToggle = async () => {
    if (isSaving) {
      return
    }
    // { ...task, done: 値 }：task の中身をコピーして、done だけを変えた新しいタスクを作る
    await save({ ...task, done: !task.done })
  }

  // 編集ボタンを押したとき：今のタスク名を入れて編集を始める
  const handleEditStart = () => {
    setDraftTitle(task.title)
    setErrorMessage(null)
    setIsEditing(true)
  }

  // 保存せずに編集をやめる
  const handleCancel = () => {
    if (isSaving) {
      return
    }
    setErrorMessage(null)
    setIsEditing(false)
  }

  // 入力したタスク名を保存する。失敗したときは、入力し直さずに済むよう編集中のままにする
  const handleSave = async () => {
    if (isSaving) {
      return
    }
    const title = draftTitle.trim()
    if (title === '') {
      setErrorMessage('タスク名を入力してください')
      return
    }
    // 変わっていなければ、通信せずに編集を終える
    if (title === task.title) {
      handleCancel()
      return
    }
    if (await save({ ...task, title })) {
      setIsEditing(false)
    }
  }

  // 入力欄でキーが押されたとき：Enter で保存、Esc で取消
  const handleKeyDown = (e: KeyboardEvent<HTMLInputElement>) => {
    // 日本語入力の変換中は何もしない（Enter は変換の確定、Esc は変換の取り消しに使われるため）
    if (e.nativeEvent.isComposing || e.keyCode === 229) {
      return
    }
    if (e.key === 'Enter') {
      void handleSave()
    } else if (e.key === 'Escape') {
      handleCancel()
    }
  }

  // checked に task.done を渡すので、保存に成功して task が変わったときにだけチェックが切り替わる
  const checkbox = (
    <input
      type="checkbox"
      checked={task.done}
      onChange={handleToggle}
      aria-label={isEditing ? task.title : undefined}
      className={`accent-accent size-[18px] shrink-0 ${focusRing}`}
    />
  )

  return (
    <li>
      {isEditing ? (
        <div className="flex items-center gap-3 py-2 pr-2 pl-4">
          {checkbox}
          <input
            ref={inputRef}
            type="text"
            aria-label="タスク名を編集"
            value={draftTitle}
            onChange={(e) => setDraftTitle(e.target.value)}
            onKeyDown={handleKeyDown}
            className={`border-line min-w-0 flex-1 rounded-md border px-2 py-1 text-[15px] ${focusRing}`}
          />
          {/* スマホには Esc キーがないので、ボタンでも保存・取消をできるようにする */}
          <div className="flex shrink-0">
            <button
              type="button"
              onClick={handleSave}
              disabled={isSaving}
              className={`text-text-main rounded-md px-2 py-1 text-sm font-medium disabled:opacity-50 ${focusRing}`}
            >
              保存
            </button>
            <button
              type="button"
              onClick={handleCancel}
              disabled={isSaving}
              className={`text-text-sub hover:text-text-main rounded-md px-2 py-1 text-sm disabled:opacity-50 ${focusRing}`}
            >
              取消
            </button>
          </div>
        </div>
      ) : (
        // group：子の要素が「この行にカーソルが乗ったか」「行の中にフォーカスがあるか」を使えるようにする目印
        <div className="group flex items-center gap-1 pr-2">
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
              ref={editButtonRef}
              type="button"
              onClick={handleEditStart}
              disabled={isSaving}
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
        </div>
      )}

      {/* 更新に失敗したときのメッセージ（失敗したときだけ、行の下に表示） */}
      {errorMessage && (
        <p role="alert" className="text-error px-4 pb-2 text-[13px]">
          ⚠ {errorMessage}
        </p>
      )}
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
