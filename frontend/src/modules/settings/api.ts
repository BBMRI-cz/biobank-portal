import { z } from 'zod'

const required = z.string().trim().min(1, 'Required')
const httpUrl = z
  .string()
  .trim()
  .regex(/^https?:\/\/\S+$/, 'Must be an http:// or https:// URL')

export const settingsSchema = z.object({
  biobankName: required,
  biobankDirectoryId: z
    .string()
    .trim()
    .regex(
      /^bbmri-eric:ID:CZ_[A-Za-z0-9_]+$/,
      'Must look like bbmri-eric:ID:CZ_<local id>, e.g. bbmri-eric:ID:CZ_MMCI',
    ),
  directoryUrl: httpUrl,
  directoryTimeoutSeconds: z
    .number({ error: 'Enter a whole number of seconds' })
    .int('Enter a whole number of seconds')
    .min(1, 'Must be between 1 and 300 seconds')
    .max(300, 'Must be between 1 and 300 seconds'),
  directoryVerifyBiobank: z.boolean(),
  oidcAuthority: httpUrl,
  oidcClientId: required,
  oidcScope: required,
})

export type Settings = z.infer<typeof settingsSchema>
export type SettingsField = keyof Settings
export type FieldErrors = Partial<Record<SettingsField, string>>

export class SettingsError extends Error {
  readonly status: number
  readonly fieldErrors: FieldErrors

  constructor(message: string, status: number, fieldErrors: FieldErrors = {}) {
    super(message)
    this.name = 'SettingsError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

const problemSchema = z.object({
  detail: z.string().optional(),
  errors: z.record(z.string(), z.string()).optional(),
})

async function toError(response: Response, action: string): Promise<SettingsError> {
  if (response.status === 401) {
    return new SettingsError(`You need to be signed in to ${action} the settings.`, response.status)
  }
  if (response.status === 403) {
    return new SettingsError(`Only BBMRI.cz admins can ${action} the settings.`, response.status)
  }
  const problem = problemSchema.safeParse(await response.json().catch(() => null))
  if (response.status === 400 && problem.success) {
    return new SettingsError(
      problem.data.detail ?? 'Some settings are invalid.',
      400,
      problem.data.errors as FieldErrors,
    )
  }
  return new SettingsError(
    `Could not ${action} the settings: HTTP ${response.status}`,
    response.status,
  )
}

async function parse(response: Response): Promise<Settings> {
  const result = settingsSchema.safeParse(await response.json())
  if (!result.success) {
    throw new SettingsError('The backend returned invalid settings.', response.status)
  }
  return result.data
}

export async function fetchSettings(
  apiBaseUrl: string,
  fetchFn: typeof fetch = fetch,
): Promise<Settings> {
  const response = await fetchFn(`${apiBaseUrl}/settings`, {
    headers: { Accept: 'application/json' },
  })
  if (!response.ok) {
    throw await toError(response, 'view')
  }
  return parse(response)
}

export async function saveSettings(
  apiBaseUrl: string,
  settings: Settings,
  fetchFn: typeof fetch = fetch,
): Promise<Settings> {
  const response = await fetchFn(`${apiBaseUrl}/settings`, {
    method: 'PUT',
    headers: { Accept: 'application/json', 'Content-Type': 'application/json' },
    body: JSON.stringify(settings),
  })
  if (!response.ok) {
    throw await toError(response, 'change')
  }
  return parse(response)
}
