import { useState } from 'react'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { FormField } from './FormField'

describe('FormField', () => {
  it('ラベルの付いた入力欄に、渡した値が表示される', () => {
    render(
      <FormField
        id="email"
        label="メールアドレス"
        type="email"
        autoComplete="off"
        value="taro@example.com"
        onChange={() => {}}
      />,
    )

    expect(screen.getByLabelText('メールアドレス')).toHaveValue('taro@example.com')
  })

  it('入力すると、入力した値でonChangeが呼ばれる', async () => {
    const user = userEvent.setup()
    const handleChange = vi.fn()
    render(
      <FormField
        id="email"
        label="メールアドレス"
        type="email"
        autoComplete="off"
        value=""
        onChange={handleChange}
      />,
    )

    await user.type(screen.getByLabelText('メールアドレス'), 'a')

    expect(handleChange).toHaveBeenCalledWith('a')
  })

  it('パスワード用なら、入力した文字が隠れる種類になっている', () => {
    render(
      <FormField
        id="password"
        label="パスワード"
        type="password"
        autoComplete="new-password"
        value=""
        onChange={() => {}}
      />,
    )

    expect(screen.getByLabelText('パスワード')).toHaveAttribute('type', 'password')
  })

  it('自動入力の設定が、入力欄に付いている', () => {
    render(
      <FormField
        id="password"
        label="パスワード"
        type="password"
        autoComplete="new-password"
        value=""
        onChange={() => {}}
      />,
    )

    expect(screen.getByLabelText('パスワード')).toHaveAttribute('autocomplete', 'new-password')
  })

  it('全部消すと、空の文字でonChangeが呼ばれる', async () => {
    const user = userEvent.setup()
    const handleChange = vi.fn()
    render(
      <FormField
        id="password"
        label="パスワード"
        type="password"
        autoComplete="new-password"
        value="abc"
        onChange={handleChange}
      />,
    )

    await user.clear(screen.getByLabelText('パスワード'))

    expect(handleChange).toHaveBeenCalledWith('')
  })

  it('続けて入力すると、全部の文字が表示される', async () => {
    // FormField は自分では値を覚えないので、値を覚える親の部品を用意する
    function TestForm() {
      const [value, setValue] = useState('')
      return (
        <FormField
          id="password"
          label="パスワード"
          type="password"
          autoComplete="new-password"
          value={value}
          onChange={setValue}
        />
      )
    }
    const user = userEvent.setup()
    render(<TestForm />)

    await user.type(screen.getByLabelText('パスワード'), 'password123')

    expect(screen.getByLabelText('パスワード')).toHaveValue('password123')
  })
})
