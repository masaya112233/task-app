type FormFieldProps = {
  id: string
  label: string
  type: 'email' | 'password'
  // ブラウザの自動入力やパスワード管理機能に、何の欄かを伝える値
  autoComplete: 'off' | 'current-password' | 'new-password'
  value: string
  // 入力されたときに、新しい値を渡して呼ぶ関数
  onChange: (value: string) => void
}

// ラベル付きの入力欄（設定の画面で同じ形をくり返し書かないように部品にしている）
export function FormField({ id, label, type, autoComplete, value, onChange }: FormFieldProps) {
  return (
    <div className="flex flex-col gap-1">
      <label htmlFor={id} className="text-sm">
        {label}
      </label>
      <input
        id={id}
        type={type}
        autoComplete={autoComplete}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        className="border-line focus-visible:outline-accent rounded border px-3 py-2 focus-visible:outline-2 focus-visible:outline-offset-2"
      />
    </div>
  )
}
