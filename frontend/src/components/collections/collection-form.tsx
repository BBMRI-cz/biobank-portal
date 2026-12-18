import { useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { CircleCheck, LoaderCircle, TriangleAlert } from 'lucide-react'

import {
  Alert,
  AlertDescription,
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
  AlertTitle,
  Button,
  Form,
} from '@e-infra/design-system'
import { CollectionFields } from '@/components/collections/collection-fields'
import {
  changedFields,
  collectionFormSchema,
  displayValue,
  fieldLabels,
  isStale,
  serverFieldErrors,
  stagingData,
  toFormValues,
  toUpdate,
  type FormValues,
} from '@/modules/collection/form'
import {
  useCollectionAction,
  useReloadCollection,
  useSaveCollection,
} from '@/modules/collection/api'
import {
  type CodeLists,
  type CollectionDetail,
  type CollectionField,
} from '@/modules/collection/schema'

type CollectionFormProps = {
  apiBaseUrl: string
  detail: CollectionDetail
  codeLists: CodeLists
}

export function CollectionForm({ apiBaseUrl, detail, codeLists }: CollectionFormProps) {
  const form = useForm<FormValues>({
    resolver: zodResolver(collectionFormSchema),
    defaultValues: toFormValues(stagingData(detail)),
  })
  const [saved, setSaved] = useState(false)
  const save = useSaveCollection(apiBaseUrl, detail.id)
  const discard = useCollectionAction(apiBaseUrl, detail.id, 'discard')
  const reloadCollection = useReloadCollection(apiBaseUrl, detail.id)

  const { isDirty } = form.formState
  const busy = save.isPending || discard.isPending
  const stale = isStale(save.error)
  const published: Partial<Record<CollectionField, string>> = {}
  if (detail.directory && detail.local) {
    for (const field of changedFields(detail.directory, detail.local)) {
      published[field] = displayValue(field, detail.directory, codeLists)
    }
  }
  const directoryChanges =
    detail.status === 'CONFLICT' && detail.localBase && detail.directory
      ? changedFields(detail.localBase, detail.directory)
      : []

  function load(next: CollectionDetail) {
    form.reset(toFormValues(stagingData(next)))
  }

  const submit = form.handleSubmit((values) => {
    setSaved(false)
    save.mutate(toUpdate(values, detail.version), {
      onSuccess: (next) => {
        setSaved(true)
        load(next)
      },
      onError: (error) => {
        for (const [field, message] of serverFieldErrors(error)) {
          form.setError(field as keyof FormValues, { type: 'server', message })
        }
      },
    })
  })

  async function reload() {
    const fresh = await reloadCollection()
    save.reset()
    load(fresh)
  }

  function resetForm() {
    load(detail)
    setSaved(false)
    save.reset()
  }

  return (
    <Form {...form}>
      <form noValidate onSubmit={(event) => void submit(event)} className="flex flex-col gap-6">
        {directoryChanges.length > 0 && (
          <Alert variant="warning">
            <TriangleAlert aria-hidden />
            <AlertTitle>The published record changed after this collection was edited</AlertTitle>
            <AlertDescription className="flex flex-col gap-2">
              <span>
                Check the new Directory values. Save the form to keep the staging values, or discard
                the staging changes to use the published values.
              </span>
              <ul className="list-disc pl-5">
                {directoryChanges.map((name) => (
                  <li key={name}>
                    {fieldLabels[name]}: now{' '}
                    {detail.directory ? displayValue(name, detail.directory, codeLists) : '—'} (was{' '}
                    {detail.localBase ? displayValue(name, detail.localBase, codeLists) : '—'})
                  </li>
                ))}
              </ul>
            </AlertDescription>
          </Alert>
        )}

        <CollectionFields codeLists={codeLists} published={published} disabled={busy} />

        {save.isError && (
          <Alert variant={stale ? 'warning' : 'error'}>
            <TriangleAlert aria-hidden />
            <AlertTitle>
              {stale ? 'Someone else changed this collection' : 'The collection was not saved'}
            </AlertTitle>
            <AlertDescription className="flex flex-col items-start gap-3">
              <span>
                {stale
                  ? 'Your changes were not saved. Reload the collection to see the current values, then make your changes again.'
                  : save.error.message}
              </span>
              {stale && (
                <Button type="button" variant="outline" size="sm" onClick={() => void reload()}>
                  Reload the collection
                </Button>
              )}
            </AlertDescription>
          </Alert>
        )}
        {discard.isError && (
          <Alert variant="error">
            <TriangleAlert aria-hidden />
            <AlertTitle>The staging changes were not discarded</AlertTitle>
            <AlertDescription>{discard.error.message}</AlertDescription>
          </Alert>
        )}

        <div className="flex flex-wrap items-center gap-3">
          <Button type="submit" disabled={busy}>
            {save.isPending && <LoaderCircle className="animate-spin" aria-hidden />}
            {save.isPending ? 'Saving…' : 'Save to staging'}
          </Button>
          <Button type="button" variant="outline" disabled={busy || !isDirty} onClick={resetForm}>
            Reset form
          </Button>
          {detail.local && detail.directory && (
            <AlertDialog>
              <AlertDialogTrigger asChild>
                <Button type="button" variant="ghost" disabled={busy}>
                  Discard staging changes
                </Button>
              </AlertDialogTrigger>
              <AlertDialogContent>
                <AlertDialogHeader>
                  <AlertDialogTitle>Use the published values?</AlertDialogTitle>
                  <AlertDialogDescription>
                    All changes made in the portal to this collection are discarded. The values
                    published in the Directory are used again, also in the FHIR module.
                  </AlertDialogDescription>
                </AlertDialogHeader>
                <AlertDialogFooter>
                  <AlertDialogCancel>Keep the changes</AlertDialogCancel>
                  <AlertDialogAction
                    variant="error"
                    onClick={() =>
                      discard.mutate(detail.version, {
                        onSuccess: (next) => {
                          setSaved(false)
                          load(next)
                        },
                      })
                    }
                  >
                    Discard changes
                  </AlertDialogAction>
                </AlertDialogFooter>
              </AlertDialogContent>
            </AlertDialog>
          )}
          <output className="flex items-center gap-2 text-sm text-text-muted">
            {saved && !isDirty && (
              <>
                <CircleCheck className="size-4 text-success-700" aria-hidden />
                Saved to staging.
              </>
            )}
            {isDirty && 'You have unsaved changes.'}
          </output>
        </div>
      </form>
    </Form>
  )
}
