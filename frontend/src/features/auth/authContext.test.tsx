import { render } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { useAuth } from './authContext'

function TestPage() {
  useAuth()
  return null
}

describe('useAuth', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('AuthProviderの外で使うと、包み忘れを伝える例外を投げる', () => {
    // React がエラーの内容をコンソールに出すので、テストの表示が読みにくくならないように止める
    vi.spyOn(console, 'error').mockImplementation(() => {})

    expect(() => render(<TestPage />)).toThrow('useAuth は AuthProvider の中で使ってください')
  })
})
