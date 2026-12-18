import { Archive, ArchiveRestore, LoaderCircle, TriangleAlert } from 'lucide-react'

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
} from '@e-infra/design-system'
import { isStale } from '@/modules/collection/form'
import { useCollectionAction, useReloadCollection } from '@/modules/collection/api'
import { type CollectionDetail } from '@/modules/collection/schema'

type WithdrawControlProps = {
  apiBaseUrl: string
  detail: CollectionDetail
  name: string
}

export function WithdrawControl({ apiBaseUrl, detail, name }: WithdrawControlProps) {
  const withdraw = useCollectionAction(apiBaseUrl, detail.id, 'withdraw')
  const restore = useCollectionAction(apiBaseUrl, detail.id, 'restore')
  const reload = useReloadCollection(apiBaseUrl, detail.id)
  const pending = withdraw.isPending || restore.isPending
  const failed = withdraw.error ?? restore.error

  if (detail.withdrawnInDirectory) {
    return null
  }

  return (
    <div className="flex flex-col items-start gap-3">
      {detail.withdrawnLocally ? (
        <Button
          type="button"
          variant="outline"
          disabled={pending}
          onClick={() => restore.mutate(detail.version)}
        >
          {restore.isPending ? (
            <LoaderCircle className="animate-spin" aria-hidden />
          ) : (
            <ArchiveRestore aria-hidden />
          )}
          Restore collection
        </Button>
      ) : (
        <AlertDialog>
          <AlertDialogTrigger asChild>
            <Button type="button" variant="outline" disabled={pending}>
              {withdraw.isPending ? (
                <LoaderCircle className="animate-spin" aria-hidden />
              ) : (
                <Archive aria-hidden />
              )}
              Withdraw collection
            </Button>
          </AlertDialogTrigger>
          <AlertDialogContent>
            <AlertDialogHeader>
              <AlertDialogTitle>Withdraw {name}?</AlertDialogTitle>
              <AlertDialogDescription>
                The collection stays in the portal with its staging values, but it is no longer
                passed to the FHIR module. The published Directory record is not changed. You can
                restore the collection later.
              </AlertDialogDescription>
            </AlertDialogHeader>
            <AlertDialogFooter>
              <AlertDialogCancel>Cancel</AlertDialogCancel>
              <AlertDialogAction variant="error" onClick={() => withdraw.mutate(detail.version)}>
                Withdraw
              </AlertDialogAction>
            </AlertDialogFooter>
          </AlertDialogContent>
        </AlertDialog>
      )}
      {failed && (
        <Alert variant={isStale(failed) ? 'warning' : 'error'}>
          <TriangleAlert aria-hidden />
          <AlertTitle>
            {detail.withdrawnLocally
              ? 'The collection was not restored'
              : 'The collection was not withdrawn'}
          </AlertTitle>
          <AlertDescription className="flex flex-col items-start gap-3">
            <span>{failed.message}</span>
            {isStale(failed) && (
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => {
                  withdraw.reset()
                  restore.reset()
                  void reload()
                }}
              >
                Reload the collection
              </Button>
            )}
          </AlertDescription>
        </Alert>
      )}
    </div>
  )
}
