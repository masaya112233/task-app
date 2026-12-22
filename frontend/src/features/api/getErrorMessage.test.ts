import { describe, expect, it } from 'vitest'
import { getErrorMessage } from './getErrorMessage'

describe('getErrorMessage', () => {
  it('messageが文字列なら、その文字列を返す', () => {
    // 準備
    const data = { message: 'タスク名を入力してください' }

    // 実行
    const result = getErrorMessage(data)

    // 確認
    expect(result).toBe('タスク名を入力してください')
  })

  it('nullなら、nullを返す', () => {
    const result = getErrorMessage(null)

    expect(result).toBeNull()
  })

  it('messageプロパティがないなら、nullを返す', () => {
    const data = { error: 'x' }

    const result = getErrorMessage(data)

    expect(result).toBeNull()
  })

  it.each([
    ['messageが数字', { message: 123 }],
    ['オブジェクトではなく文字列', 'エラー'],
    ['undefined', undefined],
  ])('%sなら、nullを返す', (_name, data) => {
    expect(getErrorMessage(data)).toBeNull()
  })
})
