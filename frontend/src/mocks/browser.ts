import { setupWorker } from 'msw/browser'
import { handlers } from './handlers'

// ブラウザ用のMSW（handlers に書いた通信を受け止める）
export const worker = setupWorker(...handlers)