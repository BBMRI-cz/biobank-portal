import {
  Badge,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  cn,
} from '@e-infra/design-system'
import { tableHeaderClass } from '@/lib/format'
import { changedFields, displayValue, fieldLabels } from '@/modules/collection/form'
import {
  type CodeLists,
  type CollectionDetail,
  type CollectionField,
} from '@/modules/collection/schema'

type CollectionComparisonProps = {
  detail: CollectionDetail
  codeLists: CodeLists | undefined
}

const fields = Object.keys(fieldLabels) as CollectionField[]

export function CollectionComparison({ detail, codeLists }: CollectionComparisonProps) {
  const { directory: published } = detail
  const staging = detail.local ?? detail.directory
  const changed = published && detail.local ? changedFields(published, detail.local) : []

  return (
    <div className="flex flex-col gap-3">
      <p className="text-sm text-text-muted">
        {!published &&
          'This collection was created in the portal and is not published in the Directory yet.'}
        {published &&
          changed.length === 0 &&
          'The staging values are the same as the published Directory record.'}
        {published &&
          changed.length > 0 &&
          `${changed.length} ${changed.length === 1 ? 'field differs' : 'fields differ'} from the published Directory record.`}
      </p>
      <Table>
        <TableHeader className={tableHeaderClass}>
          <TableRow>
            <TableHead className="w-48">Field</TableHead>
            <TableHead>Published (Directory)</TableHead>
            <TableHead>Staging (portal)</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {fields.map((field) => {
            const differs = changed.includes(field)
            return (
              <TableRow key={field}>
                <TableCell className="align-top font-medium">
                  <div className="flex flex-col items-start gap-1">
                    {fieldLabels[field]}
                    {differs && (
                      <Badge variant="outline" className="bg-info-100 text-info-900">
                        Changed
                      </Badge>
                    )}
                  </div>
                </TableCell>
                <TableCell className="align-top break-words whitespace-normal text-text-muted">
                  {published ? displayValue(field, published, codeLists) : '—'}
                </TableCell>
                <TableCell
                  className={cn(
                    'align-top break-words whitespace-normal',
                    differs && 'font-semibold text-link',
                  )}
                >
                  {staging ? displayValue(field, staging, codeLists) : '—'}
                </TableCell>
              </TableRow>
            )
          })}
        </TableBody>
      </Table>
    </div>
  )
}
