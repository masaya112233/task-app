type ErrorMessageProps = {
  message: string | null
  // 余白や枠線など、置く場所によって変わる見た目
  className: string
}

// エラーメッセージを表示する。メッセージがなければ何も表示しない
export function ErrorMessage({ message, className }: ErrorMessageProps) {
  if (!message) {
    return null
  }
  return (
    <p role="alert" className={`text-error ${className}`}>
      ⚠ {message}
    </p>
  )
}
