import type { Task } from './task'

// タスク画面（今はレイアウトだけ。追加・完了・削除・絞り込み・保存などの動きはまだない）

// 見た目を確認するための仮のデータ（レイアウト.md の初回サンプル4件と同じ内容）
const sampleTasks: Task[] = [
  { id: '1', title: '企画書のドラフトを書く', done: false, priority: 'high' },
  { id: '2', title: '歯医者の予約', done: false },
  { id: '3', title: '牛乳と卵を買う', done: false },
  { id: '4', title: 'メールの返信', done: true },
]

// 絞り込みタブの表示名
const filterLabels = ['すべて', '未完了', '完了']

// 今日の日付を「12月15日 火曜日」の形の文字列にする
function formatToday(): string {
  const today = new Date()
  const weekday = today.toLocaleDateString('ja-JP', { weekday: 'long' })
  return `${today.getMonth() + 1}月${today.getDate()}日 ${weekday}`
}

// キーボード操作でフォーカスが当たったときに出す青い輪（全部のボタン・入力欄で共通）
const focusRing =
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent'

export function TasksPage() {
  const tasks = sampleTasks
  const doneCount = tasks.filter((task) => task.done).length
  const totalCount = tasks.length
  // 進み具合バーの幅（%）。タスクが0件のときは 0 にする（0で割らないため）
  const progressPercent = totalCount === 0 ? 0 : (doneCount / totalCount) * 100
  // 今は「すべて」タブが選ばれている状態で表示する
  const selectedFilter = 'すべて'

  return (
    // カードを横方向の中央に置く（背景色と画面の高さは HeaderLayout 側で指定している）
    <main className="flex justify-center px-4 py-10">
      {/* カード：最大幅はスマホ 420px、画面幅 768px 以上（md:）では 720px に広げる。
          角丸 16px、0.5px の薄い枠線、影なし。余白は上24・左右22・下16px */}
      <div className="bg-card border-divider h-fit w-full max-w-[420px] rounded-2xl md:max-w-[720px] border-[0.5px] px-[22px] pt-6 pb-4">
        {/* ===== カード内のヘッダー（日付・見出し・完了数。画面上部のヘッダーとは別） ===== */}
        {/* 左右に分けて置き、items-end で下揃えにする */}
        <header className="flex items-end justify-between gap-4">
          <div>
            <p className="text-text-sub text-xs">{formatToday()}</p>
            <h1 className="text-[22px] font-medium">今日のタスク</h1>
          </div>
          <p className="text-text-sub shrink-0 text-[13px]">
            {doneCount} / {totalCount} 完了
          </p>
        </header>

        {/* ===== 進み具合バー ===== */}
        {/* 外側が灰色の土台、内側の青い部分の幅で割合を表す。幅は 0.3 秒でなめらかに変わる */}
        <div className="bg-divider mt-3 mb-[18px] h-1 overflow-hidden rounded-[2px]">
          <div
            className="bg-accent h-full rounded-[2px] transition-[width] duration-300"
            style={{ width: `${progressPercent}%` }}
          />
        </div>

        {/* ===== 入力欄 ===== */}
        <div className="flex gap-2">
          {/* aria-label：見出しのラベルがない入力欄に、読み上げ用の名前を付ける */}
          <input
            type="text"
            aria-label="新しいタスク名"
            placeholder="資料を印刷する"
            className={`border-divider placeholder:text-text-faint h-9 min-w-0 flex-1 rounded-lg border-[0.5px] px-3 text-[15px] ${focusRing}`}
          />
          {/* 「＋」アイコンだけの正方形ボタン（幅・高さとも 40px） */}
          <button
            type="button"
            aria-label="追加"
            className={`border-divider text-text-sub flex size-10 shrink-0 items-center justify-center rounded-lg border-[0.5px] ${focusRing}`}
          >
            <PlusIcon />
          </button>
        </div>
        {/* 空欄で追加しようとしたときのエラー文（text-error, 13px）は、動きを付けるときに追加する */}

        {/* ===== 絞り込みタブ ===== */}
        <div className="mt-4 flex gap-1">
          {filterLabels.map((label) => {
            const isSelected = label === selectedFilter
            return (
              // aria-pressed：ボタンが選ばれている（押されている）状態かを読み上げソフトに伝える
              <button
                key={label}
                type="button"
                aria-pressed={isSelected}
                className={`rounded-full px-3 py-[5px] text-[13px] ${focusRing} ${
                  isSelected ? 'bg-accent-soft text-accent-text' : 'text-text-sub'
                }`}
              >
                {label}
              </button>
            )
          })}
        </div>

        {/* ===== タスク一覧 ===== */}
        {/* divide-y：行と行の間にだけ区切り線を引く。最初と最後の行の外側には引かない */}
        <ul className="divide-divider mt-2 divide-y-[0.5px]">
          {tasks.map((task) => (
            <TaskRow key={task.id} task={task} />
          ))}
        </ul>
        {/* 絞り込み結果が0件のときのメッセージは、絞り込みの動きを付けるときに追加する */}

        {/* ===== フッター ===== */}
        <footer className="mt-3 flex items-center justify-between text-xs">
          <p className="text-text-sub">残り {totalCount - doneCount} 件</p>
          <button type="button" className={`text-text-sub rounded px-1 ${focusRing}`}>
            完了済みを削除
          </button>
        </footer>
      </div>
    </main>
  )
}

// タスク一覧の1行：丸いチェック → タスク名 → （あれば）優先度タグ → 削除ボタン
function TaskRow({ task }: { task: Task }) {
  return (
    // group：子の要素が「この行にカーソルが乗ったか」を使えるようにする目印
    <li className="group flex items-center gap-3 py-[11px]">
      {/* 丸いチェック：直径 20px。完了なら青く塗りつぶして白いチェックマークを出す */}
      <button
        type="button"
        aria-label={task.done ? '未完了に戻す' : '完了にする'}
        className={`flex size-5 shrink-0 items-center justify-center rounded-full border-[1.5px] ${focusRing} ${
          task.done ? 'border-accent bg-accent text-white' : 'border-text-faint'
        }`}
      >
        {task.done && <CheckIcon />}
      </button>

      {/* タスク名：完了したら薄い文字色＋取り消し線。長い名前は折り返す（min-w-0 ＋ break-words） */}
      <span
        className={`min-w-0 flex-1 text-[15px] break-words ${
          task.done ? 'text-text-faint line-through' : ''
        }`}
      >
        {task.title}
      </span>

      {/* 優先度「高」タグ：完了したタスクでは出さない */}
      {task.priority === 'high' && !task.done && (
        <span className="bg-priority-high-bg text-priority-high-text shrink-0 rounded-md px-2 py-0.5 text-[11px]">
          高
        </span>
      )}

      {/* 削除ボタン：
          - スマホなど、カーソルを乗せられない端末では常に表示する
          - カーソルを乗せられる端末（hover:hover）では普段は透明にし、行にカーソルを乗せたときか、
            キーボードでフォーカスが当たったときだけ表示する */}
      <button
        type="button"
        aria-label="削除"
        className={`text-text-faint shrink-0 rounded p-1 group-hover:opacity-100 focus-visible:opacity-100 [@media(hover:hover)]:opacity-0 ${focusRing}`}
      >
        <TrashIcon />
      </button>
    </li>
  )
}

// ===== アイコン（SVG で描く。aria-hidden で読み上げの対象から外す） =====

function PlusIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" className="size-5" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
      <path d="M12 5v14M5 12h14" />
    </svg>
  )
}

function CheckIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" className="size-3" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round">
      <path d="M5 12.5l4.5 4.5L19 7.5" />
    </svg>
  )
}

function TrashIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" className="size-4" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
      <path d="M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3" />
    </svg>
  )
}
