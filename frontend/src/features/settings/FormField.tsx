type FormFieldProps = {
  id: string
  label: string
  type: 'email' | 'password'
  autoComplete: 'off' | 'current-password' | 'new-password'
  value: string
  onChange: (value: string) => void
}

// ラベル付きの入力欄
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
        onChange={(event) => onChange(event.target.value)}
        className="border-line focus-visible:outline-accent rounded border px-3 py-2 focus-visible:outline-2 focus-visible:outline-offset-2"
      />
    </div>
  )
}
