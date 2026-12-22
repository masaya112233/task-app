import { useEffect, useRef, useState } from 'react'
import type { KeyboardEvent } from 'react'
import type { Task } from './task'

const focusRingClass =
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent'

type TaskRowProps = {
  task: Task
  onUpdate: (task: Task) => Promise<void>
  onDelete: (id: number) => Promise<void>
}

// view：ふだんの表示、edit：編集中、confirmDelete：削除の確認中
type RowMode = 'view' | 'edit' | 'confirmDelete'

// タスク一覧の1行。完了の切り替え・編集・削除ができる
export function TaskRow({ task, onUpdate, onDelete }: TaskRowProps) {
  const [mode, setMode] = useState<RowMode>('view')
  const [draftTitle, setDraftTitle] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)

  const titleInputRef = useRef<HTMLInputElement>(null)
  const editButtonRef = useRef<HTMLButtonElement>(null)
  const deleteButtonRef = useRef<HTMLButtonElement>(null)
  const cancelDeleteButtonRef = useRef<HTMLButtonElement>(null)
  const previousModeRef = useRef<RowMode>('view')

  // 表示が変わったら、次に使う部品へフォーカスを移す（キーボードだけでも続けて操作できるように）
  useEffect(() => {
    if (mode === 'edit') {
      titleInputRef.current?.focus()
    } else if (mode === 'confirmDelete') {
      // 続けて Enter を押しても消えないように、「削除」ではなく「取消」に合わせる
      cancelDeleteButtonRef.current?.focus()
    } else if (previousModeRef.current === 'edit') {
      editButtonRef.current?.focus()
    } else if (previousModeRef.current === 'confirmDelete') {
      deleteButtonRef.current?.focus()
    }
    previousModeRef.current = mode
  }, [mode])

  // 更新や削除の通信をして、成功したかどうかを返す。失敗したらエラーを表示する
  const submitChange = async (
    sendChange: () => Promise<void>,
    fallbackMessage: string,
  ): Promise<boolean> => {
    setIsSubmitting(true)
    setErrorMessage(null)
    try {
      await sendChange()
      return true
    } catch (error) {
      setErrorMessage(error instanceof Error ? error.message : fallbackMessage)
      return false
    } finally {
      setIsSubmitting(false)
    }
  }

  // タスクの変更を保存し、成功したかどうかを返す
  const saveTask = (changedTask: Task) =>
    submitChange(() => onUpdate(changedTask), 'タスクの更新に失敗しました')

  // 完了と未完了を切り替える
  const toggleDone = async () => {
    if (isSubmitting) {
      return
    }
    await saveTask({ ...task, done: !task.done })
  }

  // 今のタスク名を入力欄に入れて、編集を始める
  const startEditing = () => {
    setDraftTitle(task.title)
    setErrorMessage(null)
    setMode('edit')
  }

  // 削除してよいかの確認を表示する
  const showDeleteConfirmation = () => {
    setErrorMessage(null)
    setMode('confirmDelete')
  }

  // 編集や削除をやめて、ふだんの表示に戻す
  const cancelAndReturnToView = () => {
    if (isSubmitting) {
      return
    }
    setErrorMessage(null)
    setMode('view')
  }

  // 入力したタスク名を保存して、編集を終える。失敗したら編集中のままにする
  const saveEditedTitle = async () => {
    if (isSubmitting) {
      return
    }
    const title = draftTitle.trim()
    if (title === '') {
      setErrorMessage('タスク名を入力してください')
      return
    }
    if (title === task.title) {
      cancelAndReturnToView()
      return
    }
    if (await saveTask({ ...task, title })) {
      setMode('view')
    }
  }

  // このタスクを削除する
  const deleteThisTask = async () => {
    if (isSubmitting) {
      return
    }
    await submitChange(() => onDelete(task.id), 'タスクの削除に失敗しました')
  }

  // 編集の入力欄で Enter が押されたら保存し、Esc が押されたら取り消す
  const handleTitleKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    // 日本語の変換を確定する Enter などには反応しない（229 は、Safari で変換中だと見分けるための値）
    if (event.nativeEvent.isComposing || event.keyCode === 229) {
      return
    }
    if (event.key === 'Enter') {
      // 編集が終わるとフォーカスが編集ボタンに移るので、同じ Enter でそのボタンまで押されないようにする
      event.preventDefault()
      void saveEditedTitle()
    } else if (event.key === 'Escape') {
      cancelAndReturnToView()
    }
  }

  // 削除の確認中に Esc が押されたら取り消す
  const handleDeleteConfirmationKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
    if (event.key === 'Escape') {
      cancelAndReturnToView()
    }
  }

  const doneCheckbox = (
    <input
      type="checkbox"
      checked={task.done}
      onChange={toggleDone}
      aria-label={mode === 'edit' ? task.title : undefined}
      className={`accent-accent size-[18px] shrink-0 ${focusRingClass}`}
    />
  )

  return (
    <li>
      {mode === 'edit' ? (
        <div className="flex items-center gap-3 py-2 pr-2 pl-4">
          {doneCheckbox}
          <input
            ref={titleInputRef}
            type="text"
            aria-label="タスク名を編集"
            value={draftTitle}
            onChange={(event) => setDraftTitle(event.target.value)}
            onKeyDown={handleTitleKeyDown}
            className={`border-line min-w-0 flex-1 rounded-md border px-2 py-1 text-[15px] ${focusRingClass}`}
          />
          <div className="flex shrink-0">
            <button
              type="button"
              onClick={saveEditedTitle}
              disabled={isSubmitting}
              className={`text-text-main rounded-md px-2 py-1 text-sm font-medium disabled:opacity-50 ${focusRingClass}`}
            >
              保存
            </button>
            <button
              type="button"
              onClick={cancelAndReturnToView}
              disabled={isSubmitting}
              className={`text-text-sub hover:text-text-main rounded-md px-2 py-1 text-sm disabled:opacity-50 ${focusRingClass}`}
            >
              取消
            </button>
          </div>
        </div>
      ) : mode === 'confirmDelete' ? (
        <div
          role="group"
          aria-label={`「${task.title}」の削除の確認`}
          onKeyDown={handleDeleteConfirmationKeyDown}
          className="flex items-center gap-3 py-2 pr-2 pl-4"
        >
          <p className="min-w-0 flex-1 text-[15px] break-words">「{task.title}」を削除しますか？</p>
          <div className="flex shrink-0">
            <button
              type="button"
              onClick={deleteThisTask}
              disabled={isSubmitting}
              className={`text-error rounded-md px-2 py-1 text-sm font-medium disabled:opacity-50 ${focusRingClass}`}
            >
              削除
            </button>
            <button
              ref={cancelDeleteButtonRef}
              type="button"
              onClick={cancelAndReturnToView}
              disabled={isSubmitting}
              className={`text-text-sub hover:text-text-main rounded-md px-2 py-1 text-sm disabled:opacity-50 ${focusRingClass}`}
            >
              取消
            </button>
          </div>
        </div>
      ) : (
        <div className="group flex items-center gap-1 pr-2">
          <label className="flex min-w-0 flex-1 cursor-pointer items-center gap-3 py-3 pl-4">
            {doneCheckbox}
            <span
              className={`min-w-0 text-[15px] break-words ${
                task.done ? 'text-text-sub line-through' : ''
              }`}
            >
              {task.title}
            </span>
          </label>

          <div className="flex shrink-0 group-focus-within:opacity-100 group-hover:opacity-100 [@media(hover:hover)]:opacity-0">
            <button
              ref={editButtonRef}
              type="button"
              onClick={startEditing}
              disabled={isSubmitting}
              aria-label={`「${task.title}」を編集`}
              className={`text-text-sub hover:text-text-main rounded-md p-1.5 ${focusRingClass}`}
            >
              <PencilIcon />
            </button>
            <button
              ref={deleteButtonRef}
              type="button"
              onClick={showDeleteConfirmation}
              disabled={isSubmitting}
              aria-label={`「${task.title}」を削除`}
              className={`text-text-sub hover:text-text-main rounded-md p-1.5 ${focusRingClass}`}
            >
              <TrashIcon />
            </button>
          </div>
        </div>
      )}

      {errorMessage && (
        <p role="alert" className="text-error px-4 pb-2 text-[13px]">
          ⚠ {errorMessage}
        </p>
      )}
    </li>
  )
}

// 編集ボタンのアイコン（鉛筆）
function PencilIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" className="size-[18px]" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
      <path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z" />
    </svg>
  )
}

// 削除ボタンのアイコン（ゴミ箱）
function TrashIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" className="size-[18px]" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
      <path d="M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3" />
    </svg>
  )
}
