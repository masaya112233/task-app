import type { ReactNode, SubmitEvent } from 'react'
import { ErrorMessage } from '../components/ErrorMessage'
import { focusRingClass } from '../components/focusRingClass'

type SettingsFormProps = {
  title: string
  description?: string
  errorMessage: string | null
  successMessage: string | null
  isSubmitting: boolean
  submitLabel: string
  submittingLabel: string
  onSubmit: (event: SubmitEvent<HTMLFormElement>) => void
  // 入力欄
  children: ReactNode
}

// 設定の画面で共通の枠。見出し・メッセージ・入力欄・送信ボタンを並べて表示する
export function SettingsForm({
  title,
  description,
  errorMessage,
  successMessage,
  isSubmitting,
  submitLabel,
  submittingLabel,
  onSubmit,
  children,
}: SettingsFormProps) {
  return (
    <main className="mx-auto max-w-sm px-5 py-6 max-md:px-[14px] max-md:py-3">
      {/* noValidate：ブラウザ標準の吹き出しを止めて、エラーの出し方をこの画面でそろえる */}
      <form
        onSubmit={onSubmit}
        noValidate
        className="border-line flex flex-col gap-4 rounded-xl border p-6 max-md:p-4"
      >
        <h1 className="text-[22px] font-bold">{title}</h1>
        {description && <p className="text-text-sub text-sm">{description}</p>}

        <ErrorMessage message={errorMessage} className="rounded border px-3 py-2 text-sm" />
        {successMessage && (
          <p role="status" className="border-line rounded border px-3 py-2 text-sm break-all">
            ✓ {successMessage}
          </p>
        )}

        {children}

        <button
          type="submit"
          disabled={isSubmitting}
          className={`border-text-main rounded border px-3 py-2 font-bold disabled:cursor-not-allowed disabled:opacity-50 ${focusRingClass}`}
        >
          {isSubmitting ? submittingLabel : submitLabel}
        </button>
      </form>
    </main>
  )
}
