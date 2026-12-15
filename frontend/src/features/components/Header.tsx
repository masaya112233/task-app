// 画面上部のヘッダー（今はレイアウトだけ。ユーザーメニューを開くなどの動きはまだない）

// レイアウト確認用の仮のメールアドレス（ログイン状態の共有を作ったら、ログイン中のユーザーに置き換える）
const sampleEmail = 'user@example.com'

export function Header() {
  return (
    // 白い帯＋下に薄い区切り線。影は付けない（フラットデザイン）
    <header className="bg-card border-divider border-b-[0.5px]">
      {/* 中身の幅はタスク画面のカードとそろえる（スマホ 420px、画面幅 768px 以上は 720px） */}
      <div className="mx-auto flex h-14 w-full max-w-[420px] items-center justify-between px-4 md:max-w-[720px]">
        {/* 左：アプリ名 */}
        <p className="text-text-main text-base font-medium">タスク管理</p>

        {/* 右：ユーザーメニューを開くボタン（丸いアイコン＋メールアドレス＋下向き矢印） */}
        <button
          type="button"
          aria-label="ユーザーメニュー"
          className="text-text-sub flex items-center gap-2 rounded-full py-1 pr-2 pl-1 text-[13px] focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent"
        >
          {/* メールアドレスの頭文字を丸の中に出す */}
          <span className="bg-accent-soft text-accent-text flex size-7 items-center justify-center rounded-full text-xs font-medium uppercase">
            {sampleEmail.charAt(0)}
          </span>
          {/* スマホでは幅が足りないので隠し、画面幅 768px 以上（md:）のときだけ表示する */}
          <span className="hidden md:inline">{sampleEmail}</span>
          <ChevronDownIcon />
        </button>
      </div>
    </header>
  )
}

// 下向きの矢印アイコン（aria-hidden で読み上げの対象から外す）
function ChevronDownIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" className="size-4" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M6 9l6 6 6-6" />
    </svg>
  )
}
