import {
  useState,
  type ChangeEvent,
  type ComponentProps,
  type FormEvent,
  type ReactNode,
} from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CircleCheck, LoaderCircle, TriangleAlert } from 'lucide-react'

import {
  Alert,
  AlertDescription,
  AlertTitle,
  Button,
  Card,
  CardContent,
  CardHeader,
  CardTitle,
  Checkbox,
  Content,
  ContentHeading,
  Input,
  Label,
} from '@e-infra/design-system'
import { useAuth } from '@/modules/auth/context'
import { useConfig } from '@/modules/config/context'
import type { RuntimeConfig } from '@/modules/config/runtime-config'
import {
  fetchSettings,
  saveSettings,
  settingsSchema,
  SettingsError,
  type FieldErrors,
  type Settings,
  type SettingsField,
} from '@/modules/settings/api'

type FormValues = Omit<Settings, 'directoryTimeoutSeconds'> & { directoryTimeoutSeconds: string }

const directoryStatusLabels: Record<RuntimeConfig['biobank']['directoryStatus'], string> = {
  FOUND: 'Found in the Directory',
  NOT_FOUND: 'Not found in the Directory',
  UNVERIFIED: 'Not verified',
}

function toFormValues(settings: Settings): FormValues {
  return { ...settings, directoryTimeoutSeconds: String(settings.directoryTimeoutSeconds) }
}

function validate(values: FormValues) {
  const timeout = values.directoryTimeoutSeconds.trim()
  return settingsSchema.safeParse({
    ...values,
    directoryTimeoutSeconds: timeout === '' ? Number.NaN : Number(timeout),
  })
}

export function SettingsPage({ apiBaseUrl }: { apiBaseUrl: string }) {
  const { authFetch } = useAuth()
  const query = useQuery({
    queryKey: ['settings', apiBaseUrl],
    queryFn: () => fetchSettings(apiBaseUrl, authFetch),
    retry: (count, error) => !(error instanceof SettingsError && error.status < 500) && count < 2,
  })

  return (
    <Content>
      <div className="flex max-w-3xl flex-col gap-6">
        <div className="flex flex-col gap-1">
          <ContentHeading className="mb-0">Settings</ContentHeading>
          <p className="text-sm text-text-muted">
            Configuration of this portal instance. Changes take effect immediately.
          </p>
        </div>
        {query.isPending && (
          <output className="flex items-center gap-2 text-text-muted">
            <LoaderCircle className="size-5 animate-spin" aria-hidden />
            Loading settings…
          </output>
        )}
        {query.isError && (
          <Alert variant="warning">
            <TriangleAlert aria-hidden />
            <AlertTitle>Settings could not be loaded</AlertTitle>
            <AlertDescription>{query.error.message}</AlertDescription>
          </Alert>
        )}
        {query.isSuccess && <SettingsForm apiBaseUrl={apiBaseUrl} saved={query.data} />}
      </div>
    </Content>
  )
}

function SettingsForm({ apiBaseUrl, saved }: { apiBaseUrl: string; saved: Settings }) {
  const queryClient = useQueryClient()
  const { biobank } = useConfig()
  const { authFetch } = useAuth()
  const [values, setValues] = useState(() => toFormValues(saved))
  const [errors, setErrors] = useState<FieldErrors>({})

  const mutation = useMutation({
    mutationFn: (settings: Settings) => saveSettings(apiBaseUrl, settings, authFetch),
    onSuccess: async (updated) => {
      queryClient.setQueryData(['settings', apiBaseUrl], updated)
      setValues(toFormValues(updated))
      await queryClient.invalidateQueries({ queryKey: ['config'] })
    },
    onError: (error) => {
      if (error instanceof SettingsError) {
        setErrors(error.fieldErrors)
      }
    },
  })

  function set(field: SettingsField, value: string | boolean) {
    setValues((current) => ({ ...current, [field]: value }))
    setErrors((current) => ({ ...current, [field]: undefined }))
    mutation.reset()
  }

  function update(field: SettingsField) {
    return (event: ChangeEvent<HTMLInputElement>) => set(field, event.target.value)
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const result = validate(values)
    if (!result.success) {
      const fieldErrors: FieldErrors = {}
      for (const issue of result.error.issues) {
        const field = issue.path[0] as SettingsField
        fieldErrors[field] ??= issue.message
      }
      setErrors(fieldErrors)
      return
    }
    setErrors({})
    mutation.mutate(result.data)
  }

  function resetForm() {
    setValues(toFormValues(saved))
    setErrors({})
    mutation.reset()
  }

  const field = (name: SettingsField) => ({
    id: name,
    name,
    error: errors[name],
  })

  return (
    <form noValidate onSubmit={submit} className="flex flex-col gap-6">
      <Card>
        <CardHeader>
          <CardTitle>Biobank</CardTitle>
        </CardHeader>
        <CardContent className="flex flex-col gap-4">
          <TextField
            {...field('biobankName')}
            label="Name"
            hint="Display name of the biobank, shown in the portal."
            value={values.biobankName}
            onChange={update('biobankName')}
          />
          <TextField
            {...field('biobankDirectoryId')}
            label="Directory ID"
            hint={
              <>
                Biobank ID in the BBMRI-ERIC Directory, e.g. bbmri-eric:ID:CZ_MMCI. Current status:{' '}
                {directoryStatusLabels[biobank.directoryStatus]}.
              </>
            }
            value={values.biobankDirectoryId}
            onChange={update('biobankDirectoryId')}
            className="font-mono"
          />
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>BBMRI-ERIC Directory</CardTitle>
        </CardHeader>
        <CardContent className="flex flex-col gap-4">
          <TextField
            {...field('directoryUrl')}
            label="GraphQL endpoint"
            type="url"
            value={values.directoryUrl}
            onChange={update('directoryUrl')}
          />
          <TextField
            {...field('directoryTimeoutSeconds')}
            label="Timeout (seconds)"
            type="number"
            inputMode="numeric"
            min={1}
            max={300}
            value={values.directoryTimeoutSeconds}
            onChange={update('directoryTimeoutSeconds')}
            className="w-32"
          />
          <div className="flex items-start gap-3">
            <Checkbox
              id="directoryVerifyBiobank"
              name="directoryVerifyBiobank"
              checked={values.directoryVerifyBiobank}
              onCheckedChange={(checked) => set('directoryVerifyBiobank', checked === true)}
              aria-describedby="directoryVerifyBiobank-hint"
              className="mt-0.5"
            />
            <div className="flex flex-col gap-1">
              <Label htmlFor="directoryVerifyBiobank">Check the biobank in the Directory</Label>
              <p id="directoryVerifyBiobank-hint" className="text-sm text-text-muted">
                Runs at startup and after every save. Turn off when the Directory is unreachable.
              </p>
            </div>
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Sign-in (OIDC)</CardTitle>
        </CardHeader>
        <CardContent className="flex flex-col gap-4">
          <p className="text-sm text-text-muted">
            Wrong values here stop everyone from signing in, including you. See the configuration
            docs for how to reset them.
          </p>
          <TextField
            {...field('oidcAuthority')}
            label="Issuer URL"
            type="url"
            value={values.oidcAuthority}
            onChange={update('oidcAuthority')}
          />
          <TextField
            {...field('oidcClientId')}
            label="Client ID"
            value={values.oidcClientId}
            onChange={update('oidcClientId')}
          />
          <TextField
            {...field('oidcScope')}
            label="Scopes"
            hint="Space-separated."
            value={values.oidcScope}
            onChange={update('oidcScope')}
          />
        </CardContent>
      </Card>

      {mutation.isError && (
        <Alert variant="warning">
          <TriangleAlert aria-hidden />
          <AlertTitle>Settings were not saved</AlertTitle>
          <AlertDescription>{mutation.error.message}</AlertDescription>
        </Alert>
      )}

      <div className="flex flex-wrap items-center gap-3">
        <Button type="submit" disabled={mutation.isPending}>
          {mutation.isPending && <LoaderCircle className="animate-spin" aria-hidden />}
          {mutation.isPending ? 'Saving…' : 'Save settings'}
        </Button>
        <Button type="button" variant="outline" disabled={mutation.isPending} onClick={resetForm}>
          Reset
        </Button>
        <output className="flex items-center gap-2 text-sm text-text-muted">
          {mutation.isSuccess && (
            <>
              <CircleCheck className="size-4 text-success-700" aria-hidden />
              Settings saved.
            </>
          )}
        </output>
      </div>
    </form>
  )
}

type TextFieldProps = Omit<ComponentProps<typeof Input>, 'id' | 'name'> & {
  id: SettingsField
  name: SettingsField
  label: string
  hint?: ReactNode
  error?: string
}

function TextField({ id, label, hint, error, ...props }: TextFieldProps) {
  const describedBy = [hint && `${id}-hint`, error && `${id}-error`].filter(Boolean).join(' ')
  return (
    <div className="flex flex-col gap-2">
      <Label htmlFor={id}>{label}</Label>
      <Input
        id={id}
        aria-invalid={error ? true : undefined}
        aria-describedby={describedBy || undefined}
        {...props}
      />
      {hint && (
        <p id={`${id}-hint`} className="text-sm text-text-muted">
          {hint}
        </p>
      )}
      {error && (
        <p id={`${id}-error`} className="text-sm text-error-700">
          {error}
        </p>
      )}
    </div>
  )
}
