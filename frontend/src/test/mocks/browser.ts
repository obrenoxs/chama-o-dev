import { setupWorker } from 'msw/browser'
import { detailHandler } from './detail.ts'
import { handlers } from './handlers.ts'
import { profileHandler } from './profile.ts'
import { demoHandlers } from './tickets.ts'

export const worker = setupWorker(...demoHandlers, profileHandler, detailHandler, ...handlers)
