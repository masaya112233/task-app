import { useEffect, useId, useRef, useState } from 'react'
import { Link } from 'react-router'
import { useAuth } from '../auth/authContext'

// ヘッダー右側のプロフィール。押すとドロップダウンメニュー（下に開く小さなメニュー）が開く。
// メニューの「ユーザーを追加」は管理者にだけ表示する

type ProfileMenuProps = {
  // プロフィールに表示するメールアドレス
  email: string
}

// キーボード操作でフォーカスが当たったときに出す輪
const focusRing =
  'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent'

export function ProfileMenu({ email }: ProfileMenuProps) {
  // メニューが開いているかどうか
  const [isOpen, setIsOpen] = useState(false)
  // ログイン中のユーザーと、ログアウトする関数（AuthProvider から受け取る）
  const { user, logout } = useAuth()
  // プロフィールとメニューを囲む部分（この外側がクリックされたらメニューを閉じるために使う）
  const containerRef = useRef<HTMLDivElement>(null)
  // プロフィールのボタン（Esc で閉じたあと、フォーカスをここに戻すために使う）
  const buttonRef = useRef<HTMLButtonElement>(null)
  // メニューに付ける ID（ボタンとメニューを結び付けて、読み上げソフトに伝えるため）。
  // useId：画面の中で重ならない ID を React に作ってもらう
  const menuId = useId()

  // メニューが開いている間だけ、「メニューの外をクリック」と「Esc キー」を見張る
  useEffect(() => {
    if (!isOpen) {
      return
    }

    // メニューの外側をクリック（タップ）したら閉じる
    const handlePointerDown = (event: PointerEvent) => {
      if (
        containerRef.current &&
        event.target instanceof Node &&
        !containerRef.current.contains(event.target)
      ) {
        setIsOpen(false)
      }
    }

    // Esc キーで閉じて、フォーカスをプロフィールのボタンに戻す
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setIsOpen(false)
        buttonRef.current?.focus()
      }
    }

    document.addEventListener('pointerdown', handlePointerDown)
    document.addEventListener('keydown', handleKeyDown)
    // 後片付け：メニューが閉じたら見張りをやめる
    return () => {
      document.removeEventListener('pointerdown', handlePointerDown)
      document.removeEventListener('keydown', handleKeyDown)
    }
  }, [isOpen])

  // 「ログアウト」を押したとき：メニューを閉じてからログアウトする。
  // 終わると user が null になり、RequireAuth がログイン画面へ移動してくれる
  const handleLogout = async () => {
    setIsOpen(false)
    await logout()
  }

  return (
    // relative：メニューをこの部分の真下に置くための基準にする。
    // min-w-0：中のメールアドレスを省略表示できるように、縮むことを許可する。スマホでは最大幅を 70% にする
    <div ref={containerRef} className="relative min-w-0 max-md:max-w-[70%]">
      {/* プロフィール（丸いアバター＋メールアドレス）。押すとメニューを開く／閉じる。
          aria-expanded：メニューが開いているかどうかを読み上げソフトに伝える
          aria-controls：このボタンがどのメニューを開くかを伝える */}
      <button
        ref={buttonRef}
        type="button"
        aria-expanded={isOpen}
        aria-controls={menuId}
        onClick={() => setIsOpen((open) => !open)}
        className={`border-line flex w-full min-w-0 items-center gap-2 rounded-full border py-1 pr-3 pl-1 ${focusRing}`}
      >
        <span className="bg-line text-text-sub flex size-7 shrink-0 items-center justify-center rounded-full">
          <UserIcon />
        </span>
        {/* truncate：1行に収まらないときは「…」で省略する。title：カーソルを乗せると全文が出る */}
        <span title={email} className="text-text-main truncate text-sm max-md:text-xs">
          {email}
        </span>
      </button>

      {/* メニュー本体（開いているときだけ表示）。
          absolute＋right-0＋top-full：プロフィールの右端にそろえて、すぐ下に重ねて表示する。
          影は付けず、枠線で区切る（フラットデザイン） */}
      {isOpen && (
        <ul
          id={menuId}
          className="bg-surface border-line absolute top-full right-0 mt-2 w-44 overflow-hidden rounded-xl border py-1"
        >
          <li>
            {/* Link：ページ全体を読み込み直さずに画面を切り替えるリンク。押したらメニューも閉じる */}
            <Link to="/settings/password" onClick={() => setIsOpen(false)} className={menuItemClass}>
              パスワードを変更
            </Link>
          </li>
          {user?.role === 'ADMIN' && (
            <li>
              <Link
                to="/settings/users/new"
                onClick={() => setIsOpen(false)}
                className={menuItemClass}
              >
                ユーザーを追加
              </Link>
            </li>
          )}
          <li>
            <button type="button" onClick={handleLogout} className={menuItemClass}>
              ログアウト
            </button>
          </li>
        </ul>
      )}
    </div>
  )
}

// メニューの項目の見た目（カーソルを乗せる・フォーカスが当たると薄いグレーの背景になる）
const menuItemClass =
  'text-text-main hover:bg-line/50 focus-visible:bg-line/50 block w-full px-4 py-2 text-left text-sm focus-visible:outline-none'

// 人の形のアイコン（アバター）。aria-hidden で読み上げの対象から外す
function UserIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" className="size-4" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      <circle cx="12" cy="8" r="4" />
      <path d="M4 21a8 8 0 0 1 16 0" />
    </svg>
  )
}
