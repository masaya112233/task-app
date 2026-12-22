import type { KeyboardEvent } from 'react'

// 日本語を変換している途中のキー操作かどうかを返す（変換を確定する Enter などを見分けるため）
export function isConvertingJapanese(event: KeyboardEvent): boolean {
  // 229 は、Safari で変換中だと見分けるための値
  return event.nativeEvent.isComposing || event.keyCode === 229
}
