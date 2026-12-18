import { useState } from 'react'
import { LoaderCircle, Plus, RefreshCw } from 'lucide-react'
import { Link } from 'react-router'

import {
  Alert,
  AlertDescription,
  AlertTitle,
  Button,
  Content,
  ContentHeading,
  Label,
  Searchbar,
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
  Small,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@e-infra/design-system'
import { SectionError } from '@/components/section-error'
import { formatDateTime, inlineLinkClass, tableHeaderClass } from '@/lib/format'
import {
  CollectionStatusBadge,
  WithdrawnBadge,
} from '@/components/collections/collection-status-badge'
import { statusLabel } from '@/modules/collection/status'
import { collectionPath, useCollectionsQuery, useImportCollections } from '@/modules/collection/api'
import {
  type CollectionListing,
  collectionStatusSchema,
  type CollectionSummary,
} from '@/modules/collection/schema'

const ALL = 'all'
const WITHDRAWN = 'withdrawn'

export function CollectionsPage({ apiBaseUrl }: { apiBaseUrl: string }) {
  const query = useCollectionsQuery(apiBaseUrl)
  const refresh = useImportCollections(apiBaseUrl)

  return (
    <Content>
      <div className="flex flex-col gap-6">
        <div className="flex flex-wrap items-end justify-between gap-4">
          <div className="flex max-w-3xl flex-col gap-1">
            <ContentHeading className="mb-0">Collections</ContentHeading>
            <p className="text-sm text-text-muted">
              Your biobank&apos;s collections. The published version comes from the BBMRI-ERIC
              Directory; changes are kept in staging in the portal and passed to the FHIR module.
              Nothing is sent to the Directory.
            </p>
          </div>
          <div className="flex flex-wrap gap-3">
            <Button
              type="button"
              variant="outline"
              disabled={refresh.isPending}
              onClick={() => refresh.mutate()}
            >
              {refresh.isPending ? (
                <LoaderCircle className="animate-spin" aria-hidden />
              ) : (
                <RefreshCw aria-hidden />
              )}
              {refresh.isPending ? 'Importing…' : 'Import from Directory'}
            </Button>
            <Button asChild>
              <Link to="/collections/new">
                <Plus aria-hidden />
                New collection
              </Link>
            </Button>
          </div>
        </div>

        {refresh.isError && (
          <Alert variant="warning">
            <AlertTitle>The import did not run</AlertTitle>
            <AlertDescription>{refresh.error.message}</AlertDescription>
          </Alert>
        )}

        {query.isPending && (
          <output className="flex items-center gap-2 text-text-muted">
            <LoaderCircle className="size-5 animate-spin" aria-hidden />
            Loading collections…
          </output>
        )}
        {query.isError && (
          <SectionError
            title="Collections could not be loaded"
            message={query.error.message}
            retrying={query.isFetching}
            onRetry={() => void query.refetch()}
          />
        )}
        {query.isSuccess && (
          <>
            <ImportNote listing={query.data} />
            <CollectionsTable collections={query.data.collections} />
          </>
        )}
      </div>
    </Content>
  )
}

function ImportNote({ listing }: { listing: CollectionListing }) {
  const { lastImport } = listing
  if (!lastImport) {
    return <Small>No import from the Directory has run since the portal started.</Small>
  }
  if (!lastImport.successful) {
    return (
      <Alert variant="warning">
        <AlertTitle>The last import from the Directory failed</AlertTitle>
        <AlertDescription>
          {formatDateTime(lastImport.at)}: {lastImport.error}. The list shows the published records
          from the last successful import.
        </AlertDescription>
      </Alert>
    )
  }
  return (
    <Small>
      Last imported from the Directory on {formatDateTime(lastImport.at)} ({lastImport.count}{' '}
      {lastImport.count === 1 ? 'collection' : 'collections'}).
    </Small>
  )
}

function matches(collection: CollectionSummary, search: string, filter: string) {
  if (filter === WITHDRAWN && !collection.withdrawn) {
    return false
  }
  if (filter !== ALL && filter !== WITHDRAWN && collection.status !== filter) {
    return false
  }
  const text = search.trim().toLowerCase()
  return (
    text === '' ||
    [collection.name, collection.acronym, collection.id].some((value) =>
      value?.toLowerCase().includes(text),
    )
  )
}

function CollectionsTable({ collections }: { collections: CollectionSummary[] }) {
  const [search, setSearch] = useState('')
  const [filter, setFilter] = useState(ALL)

  if (collections.length === 0) {
    return (
      <p className="text-text-muted">
        No collections yet. Import them from the Directory or create a new one.
      </p>
    )
  }

  const shown = collections.filter((collection) => matches(collection, search, filter))

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-col gap-4 md:flex-row md:items-end">
        <div className="flex flex-1 flex-col gap-2">
          <Label htmlFor="collection-search">Search</Label>
          <Searchbar
            id="collection-search"
            aria-label="Search collections"
            placeholder="Name, acronym or ID"
            value={search}
            onValueChange={setSearch}
            onClear={() => setSearch('')}
            className="md:max-w-md"
          />
        </div>
        <div className="flex flex-col gap-2">
          <Label htmlFor="collection-filter">Status</Label>
          <Select value={filter} onValueChange={setFilter}>
            <SelectTrigger id="collection-filter" className="w-full md:w-64">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value={ALL}>All statuses</SelectItem>
              {collectionStatusSchema.options.map((status) => (
                <SelectItem key={status} value={status}>
                  {statusLabel(status)}
                </SelectItem>
              ))}
              <SelectItem value={WITHDRAWN}>Withdrawn</SelectItem>
            </SelectContent>
          </Select>
        </div>
      </div>

      <output className="text-sm text-text-muted">
        Showing {shown.length} of {collections.length}{' '}
        {collections.length === 1 ? 'collection' : 'collections'}
      </output>

      {shown.length === 0 ? (
        <p className="text-text-muted">No collections match the search and filter.</p>
      ) : (
        <Table>
          <TableHeader className={tableHeaderClass}>
            <TableRow>
              <TableHead>Name</TableHead>
              <TableHead>ID</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Last staging change</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {shown.map((collection) => (
              <TableRow key={collection.id}>
                <TableCell className="whitespace-normal">
                  <Link to={collectionPath(collection.id)} className={inlineLinkClass}>
                    {collection.name ?? collection.id}
                  </Link>
                  {collection.acronym && collection.acronym !== collection.name && (
                    <span className="text-sm text-text-muted"> ({collection.acronym})</span>
                  )}
                </TableCell>
                <TableCell className="font-mono text-sm break-all whitespace-normal">
                  {collection.id}
                </TableCell>
                <TableCell>
                  <div className="flex flex-wrap gap-2">
                    <CollectionStatusBadge status={collection.status} />
                    {collection.withdrawn && <WithdrawnBadge />}
                  </div>
                </TableCell>
                <TableCell className="text-sm text-text-muted">
                  {collection.editedAt
                    ? `${formatDateTime(collection.editedAt)}, ${collection.editedBy ?? ''}`
                    : '—'}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      )}
    </div>
  )
}
