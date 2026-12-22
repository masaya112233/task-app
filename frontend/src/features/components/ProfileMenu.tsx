import { useEffect, useId, useRef, useState } from 'react'
import { Link } from 'react-router'
import { useAuth } from '../auth/authContext'

type ProfileMenuProps = {
  email: string
}

const focusRingClass =
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent'

// ヘッダー右側のプロフィール。押すと、パスワード変更やログアウトのメニューが開く
export function ProfileMenu({ email }: ProfileMenuProps) {
  const [isMenuOpen, setIsMenuOpen] = useState(false)
  const { user, logout } = useAuth()
  const containerRef = useRef<HTMLDivElement>(null)
  const profileButtonRef = useRef<HTMLButtonElement>(null)
  const menuId = useId()

  // メニューが開いている間だけ、外側のクリックと Esc キーを見張る
  useEffect(() => {
    if (!isMenuOpen) {
      return
    }

    // メニューの外側が押されたら閉じる
    const closeMenuOnOutsideClick = (event: PointerEvent) => {
      if (
        containerRef.current &&
        event.target instanceof Node &&
        !containerRef.current.contains(event.target)
      ) {
        setIsMenuOpen(false)
      }
    }

    // Esc キーが押されたら閉じて、フォーカスをプロフィールのボタンに戻す
    const closeMenuOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setIsMenuOpen(false)
        profileButtonRef.current?.focus()
      }
    }

    document.addEventListener('pointerdown', closeMenuOnOutsideClick)
    document.addEventListener('keydown', closeMenuOnEscape)
    return () => {
      document.removeEventListener('pointerdown', closeMenuOnOutsideClick)
      document.removeEventListener('keydown', closeMenuOnEscape)
    }
  }, [isMenuOpen])

  // メニューを開く／閉じる
  const toggleMenu = () => {
    setIsMenuOpen((isCurrentlyOpen) => !isCurrentlyOpen)
  }

  // メニューを閉じる
  const closeMenu = () => {
    setIsMenuOpen(false)
  }

  // メニューを閉じて、ログアウトする
  const closeMenuAndLogout = async () => {
    closeMenu()
    await logout()
  }

  return (
    <div ref={containerRef} className="relative min-w-0 max-md:max-w-[70%]">
      <button
        ref={profileButtonRef}
        type="button"
        aria-expanded={isMenuOpen}
        aria-controls={menuId}
        onClick={toggleMenu}
        className={`border-line flex w-full min-w-0 items-center gap-2 rounded-full border py-1 pr-3 pl-1 ${focusRingClass}`}
      >
        <span className="bg-line text-text-sub flex size-7 shrink-0 items-center justify-center rounded-full">
          <UserIcon />
        </span>
        <span title={email} className="text-text-main truncate text-sm max-md:text-xs">
          {email}
        </span>
      </button>

      {isMenuOpen && (
        <ul
          id={menuId}
          className="bg-surface border-line absolute top-full right-0 mt-2 w-44 overflow-hidden rounded-xl border py-1"
        >
          <li>
            <Link to="/settings/password" onClick={closeMenu} className={menuItemClass}>
              パスワードを変更
            </Link>
          </li>
          {user?.role === 'ADMIN' && (
            <li>
              <Link
                to="/settings/users/new"
                onClick={closeMenu}
                className={menuItemClass}
              >
                ユーザーを追加
              </Link>
            </li>
          )}
          <li>
            <button type="button" onClick={closeMenuAndLogout} className={menuItemClass}>
              ログアウト
            </button>
          </li>
        </ul>
      )}
    </div>
  )
}

const menuItemClass =
  'text-text-main hover:bg-line/50 focus-visible:bg-line/50 block w-full px-4 py-2 text-left text-sm focus-visible:outline-none'

// プロフィールのアイコン（人の形）
function UserIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" className="size-4" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <circle cx="12" cy="8" r="4" />
      <path d="M4 21a8 8 0 0 1 16 0" />
    </svg>
  )
}
