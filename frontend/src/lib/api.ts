export interface FieldError {
  field: string
  message: string
}

/** Any failure of a request. The message is in Portuguese and can be shown to the user. */
export class ApiError extends Error {
  /** HTTP status, or null when there was no answer from the backend. */
  readonly status: number | null
  readonly fieldErrors: FieldError[]

  constructor(message: string, status: number | null, fieldErrors: FieldError[] = []) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

/** Format of the errors sent by the backend. */
interface ProblemDetail {
  detail?: string
  errors?: FieldError[]
}

type QueryParams = Record<string, string | number | null | undefined>

const UNAVAILABLE_MESSAGE =
  'Não foi possível falar com o servidor. Verifique se o backend está no ar e tente de novo.'
const UNEXPECTED_MESSAGE = 'Ocorreu um erro inesperado.'

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  let response: Response
  try {
    response = await fetch(`/api${path}`, {
      method,
      headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(UNAVAILABLE_MESSAGE, null)
  }
  if (!response.ok) {
    throw await toApiError(response)
  }
  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

async function toApiError(response: Response): Promise<ApiError> {
  const isProblem = response.headers.get('Content-Type')?.includes('json') ?? false
  if (!isProblem) {
    // The backend always answers errors in JSON, so this one came from the proxy in front of it
    return response.status >= 500
      ? new ApiError(UNAVAILABLE_MESSAGE, null)
      : new ApiError(UNEXPECTED_MESSAGE, response.status)
  }
  const problem = (await response.json().catch(() => ({}))) as ProblemDetail
  return new ApiError(problem.detail ?? UNEXPECTED_MESSAGE, response.status, problem.errors)
}

/** Builds "?a=1&b=2", leaving out the parameters without a value. */
function toQueryString(params: QueryParams): string {
  const search = new URLSearchParams()
  for (const [name, value] of Object.entries(params)) {
    if (value !== null && value !== undefined) {
      search.set(name, String(value))
    }
  }
  const text = search.toString()
  return text && `?${text}`
}

export const api = {
  get: <T>(path: string, params: QueryParams = {}) =>
    request<T>('GET', path + toQueryString(params)),
  post: <T>(path: string, body: unknown) => request<T>('POST', path, body),
  put: <T>(path: string, body: unknown) => request<T>('PUT', path, body),
  delete: (path: string) => request<undefined>('DELETE', path),
}
