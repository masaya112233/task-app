// タスク1件のデータの形
export type Task = {
  id: string
  title: string
  // 完了したら true
  done: boolean
  // 優先度。"high"（高）のときだけ値が入り、ないときは項目ごと省略する
  priority?: 'high'
}
