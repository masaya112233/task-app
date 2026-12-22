import { Link } from 'react-router'
import { ProfileMenu } from './ProfileMenu'

type HeaderProps = {
  email: string
}

// 画面上部のヘッダー。タスク画面へのリンクと、プロフィールを表示する
export function Header({ email }: HeaderProps) {
  return (
    <header className="bg-surface border-line sticky top-0 z-10 border-b">
      <div className="flex h-14 items-center justify-between gap-3 px-6 max-md:h-[52px] max-md:px-[14px]">
        <Link
          to="/tasks"
          className="focus-visible:outline-accent shrink-0 rounded-md text-lg font-bold whitespace-nowrap focus-visible:outline-2 focus-visible:outline-offset-2 max-md:text-base"
        >
          タスク管理アプリ
        </Link>

        <ProfileMenu email={email} />
      </div>
    </header>
  )
}
