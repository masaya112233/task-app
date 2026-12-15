import { Link } from 'react-router'

// 画面上部のヘッダー（今はレイアウトだけ）。
// 左にアプリアイコン、右にプロフィールの2つだけを置く
// スマホ幅（767px 以下）での変更には max-md:（画面幅 768px 未満のときだけ効く）を付けている

type HeaderProps = {
  // プロフィールに表示するメールアドレス
  email: string
}

// キーボード操作でフォーカスが当たったときに出す輪
const focusRing =
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent'

export function Header({ email }: HeaderProps) {
  return (
    // sticky top-0：スクロールしても画面の上に貼り付いたままにする。
    // z-10：下の画面の内容より手前に表示する。高さは PC 56px、スマホ 52px
    <header className="bg-surface border-line sticky top-0 z-10 border-b">
      {/* 中身の幅はメイン部分（最大 640px）とそろえる */}
      <div className="mx-auto flex h-14 max-w-[640px] items-center justify-between gap-3 px-5 max-md:h-[52px] max-md:px-[14px]">
        {/* 左：アプリアイコン（ホームへのリンク）。アプリ名の文字は出さず、読み上げ用の名前だけ付ける。
            Link：React Router のリンク。<a> タグとして表示され、ページを再読み込みせずに移動する */}
        <Link
          to="/"
          aria-label="タスク管理アプリ ホーム"
          className={`bg-accent flex size-[34px] shrink-0 items-center justify-center rounded-[9px] text-white max-md:size-[30px] ${focusRing}`}
        >
          <ListChecksIcon />
        </Link>

        {/* 右：プロフィール（丸いアバター＋メールアドレスを、枠線付きのピル型にまとめる）。
            min-w-0：中のメールアドレスを省略表示できるように、縮むことを許可する。
            スマホでは最大幅を 70% にする */}
        <div className="border-line flex min-w-0 items-center gap-2 rounded-full border py-1 pr-3 pl-1 max-md:max-w-[70%]">
          <span className="bg-line text-text-sub flex size-7 shrink-0 items-center justify-center rounded-full">
            <UserIcon />
          </span>
          {/* truncate：1行に収まらないときは「…」で省略する（text-overflow: ellipsis）。
              title：カーソルを乗せると全文が出る */}
          <span title={email} className="text-text-main truncate text-sm max-md:text-xs">
            {email}
          </span>
        </div>
      </div>
    </header>
  )
}

// ===== アイコン（SVG で描く。aria-hidden で読み上げの対象から外す） =====

// チェック付きのリストのアイコン
function ListChecksIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" className="size-5 max-md:size-[18px]" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M3 7l2 2 4-4M3 17l2 2 4-4M13 6h8M13 12h8M13 18h8" />
    </svg>
  )
}

// 人の形のアイコン（アバター）
function UserIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" className="size-4" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <circle cx="12" cy="8" r="4" />
      <path d="M4 21a8 8 0 0 1 16 0" />
    </svg>
  )
}
