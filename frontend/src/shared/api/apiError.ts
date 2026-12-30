// Error body of the API (docs/05, section 9). Decide by `code`, never by `message`.
export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly path: string

  constructor(status: number, code: string, message: string, path: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.path = path
  }
}
