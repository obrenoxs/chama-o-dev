import { setupWorker } from 'msw/browser'
import { handlers } from './handlers.ts'
import { demoHandlers } from './tickets.ts'

export const worker = setupWorker(...demoHandlers, ...handlers)
