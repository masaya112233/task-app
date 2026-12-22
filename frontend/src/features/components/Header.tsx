import { Link } from 'react-router'
import { ProfileMenu } from './ProfileMenu'

// 画面上部のヘッダー。
// 左に見出し「タスク管理アプリ」（押すとタスク画面へ戻る）、右にプロフィール（押すとメニューが開く）の2つだけを置く
// スマホ幅（767px 以下）での変更には max-md:（画面幅 768px 未満のときだけ効く）を付けている

type HeaderProps = {
  // プロフィールに表示するメールアドレス
  email: string
}

export function Header({ email }: HeaderProps) {
  return (
    // sticky top-0：スクロールしても画面の上に貼り付いたままにする。
    // z-10：下の画面の内容より手前に表示する（開いたメニューもタスク一覧より手前に出る）。高さは PC 56px、スマホ 52px
    <header className="bg-surface border-line sticky top-0 z-10 border-b">
      {/* 中身は画面の横幅いっぱいに使い、見出しは左端・プロフィールは右端に置く。
          左右の余白は PC 24px、スマホ 14px */}
      <div className="flex h-14 items-center justify-between gap-3 px-6 max-md:h-[52px] max-md:px-[14px]">
        {/* 左：見出し。タスク画面へのリンク。whitespace-nowrap で途中で折り返さないようにする */}
        <Link
          to="/tasks"
          className="focus-visible:outline-accent shrink-0 rounded-md text-lg font-bold whitespace-nowrap focus-visible:outline-2 focus-visible:outline-offset-2 max-md:text-base"
        >
          タスク管理アプリ
        </Link>

        {/* 右：プロフィールとメニュー */}
        <ProfileMenu email={email} />
      </div>
    </header>
  )
}
