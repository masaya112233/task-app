import type { Task } from './task'

// タスク画面（今はレイアウトだけ。タブの切り替え・追加・完了の切り替えなどの動きはまだない）
// スマホ幅（767px 以下）での変更には max-md:（画面幅 768px 未満のときだけ効く）を付けている

// 見た目を確認するための仮のデータ
const sampleTasks: Task[] = [
  { id: '1', title: '企画書のドラフトを書く', done: false },
  { id: '2', title: '牛乳と卵を買う', done: false },
  { id: '3', title: 'メールの返信', done: true },
]

// 絞り込みタブの表示名
const tabLabels = ['すべて', '未完了', '完了']

// キーボード操作でフォーカスが当たったときに出す輪
const focusRing =
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent'

export function TasksPage() {
  const tasks = sampleTasks
  // 今は「すべて」タブが選ばれている状態で表示する
  const selectedTab = 'すべて'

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
        {/* 先頭：タスク追加の入力欄 */}
        <input
          type="text"
          aria-label="新しいタスク"
          placeholder="タスクを追加してEnter"
          className="border-line placeholder:text-text-sub block w-full border-b px-4 py-3 text-[15px] focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-accent"
        />

        {/* タスク一覧。divide-y：行と行の間にだけ枠線を引く */}
        <ul className="divide-line divide-y">
          {tasks.map((task) => (
            <li key={task.id}>
              {/* label で包むと、タイトルをクリックしてもチェックボックスが切り替わる */}
              <label className="flex cursor-pointer items-center gap-3 px-4 py-3">
                {/* defaultChecked：最初の状態だけ決める書き方（動きを付けるときに useState で管理する形に変える） */}
                <input
                  type="checkbox"
                  defaultChecked={task.done}
                  className={`accent-accent size-[18px] shrink-0 ${focusRing}`}
                />
                {/* 完了したタスクは取り消し線＋グレー文字。長い名前は折り返す */}
                <span
                  className={`min-w-0 text-[15px] break-words ${
                    task.done ? 'text-text-sub line-through' : ''
                  }`}
                >
                  {task.title}
                </span>
              </label>
            </li>
          ))}
        </ul>
      </div>
    </main>
  )
}
