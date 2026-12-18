import { Card, CardContent, CardHeader, CardTitle } from '@e-infra/design-system'

import { formatDateTime } from '@/lib/format'
import { displayValue, fieldLabels, fieldOfDataKey } from '@/modules/collection/form'
import {
  type CodeLists,
  type CollectionData,
  collectionDataSchema,
  type HistoryEntry,
} from '@/modules/collection/schema'

const actionLabels: Record<HistoryEntry['action'], string> = {
  CREATE: 'Created',
  EDIT: 'Edited',
  DISCARD: 'Discarded the staging changes',
  WITHDRAW: 'Withdrew the collection',
  RESTORE: 'Restored the collection',
}

const emptyData: CollectionData = collectionDataSchema.parse({
  name: null,
  acronym: null,
  description: null,
  url: null,
  country: null,
  contact: null,
  types: [],
  dataCategories: [],
  orderOfMagnitude: null,
  size: null,
  numberOfDonors: null,
  materials: [],
  storageTemperatures: [],
  sex: [],
  ageLow: null,
  ageHigh: null,
  ageUnit: null,
})

function describe(key: string, value: unknown, codeLists: CodeLists | undefined) {
  const field = fieldOfDataKey(key)
  if (typeof value === 'boolean') {
    return value ? 'Yes' : 'No'
  }
  if (!field) {
    return JSON.stringify(value)
  }
  const data = collectionDataSchema.safeParse({ ...emptyData, [key]: value })
  return data.success ? displayValue(field, data.data, codeLists) : JSON.stringify(value)
}

type CollectionHistoryProps = {
  history: HistoryEntry[]
  codeLists: CodeLists | undefined
}

export function CollectionHistory({ history, codeLists }: CollectionHistoryProps) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>Changes in the portal</CardTitle>
      </CardHeader>
      <CardContent>
        {history.length === 0 ? (
          <p className="text-sm text-text-muted">No changes have been made in staging yet.</p>
        ) : (
          <ol className="flex flex-col gap-4">
            {history.map((entry) => (
              <li key={`${entry.changedAt}-${entry.action}`} className="flex flex-col gap-1">
                <p className="text-sm">
                  <span className="font-semibold">{actionLabels[entry.action]}</span> by{' '}
                  {entry.changedBy},{' '}
                  <time dateTime={entry.changedAt}>{formatDateTime(entry.changedAt)}</time>
                </p>
                <ul className="list-disc pl-5 text-sm text-text-muted">
                  {Object.entries(entry.changes).map(([key, change]) => {
                    const field = fieldOfDataKey(key)
                    return (
                      <li key={key}>
                        {field ? fieldLabels[field] : key === 'withdrawn' ? 'Withdrawn' : key}:{' '}
                        {describe(key, change.before, codeLists)} →{' '}
                        {describe(key, change.after, codeLists)}
                      </li>
                    )
                  })}
                </ul>
              </li>
            ))}
          </ol>
        )}
      </CardContent>
    </Card>
  )
}
