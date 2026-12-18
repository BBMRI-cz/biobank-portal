import { ArrowLeft, LoaderCircle } from 'lucide-react'
import { Link, useParams } from 'react-router'

import {
  Alert,
  AlertDescription,
  AlertTitle,
  Card,
  CardContent,
  Content,
  ContentHeading,
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
} from '@e-infra/design-system'
import { SectionError } from '@/components/section-error'
import { formatDateTime, inlineLinkClass } from '@/lib/format'
import { CollectionComparison } from '@/components/collections/collection-comparison'
import { CollectionForm } from '@/components/collections/collection-form'
import { CollectionHistory } from '@/components/collections/collection-history'
import {
  CollectionStatusBadge,
  WithdrawnBadge,
} from '@/components/collections/collection-status-badge'
import { stagingData } from '@/modules/collection/form'
import { collectionPath, useCodeListsQuery, useCollectionQuery } from '@/modules/collection/api'
import { type CollectionDetail } from '@/modules/collection/schema'
import { WithdrawControl } from '@/components/collections/withdraw-control'

export function CollectionDetailPage({ apiBaseUrl }: { apiBaseUrl: string }) {
  const { id = '' } = useParams()
  const query = useCollectionQuery(apiBaseUrl, id)
  const codeLists = useCodeListsQuery(apiBaseUrl)

  return (
    <Content>
      <div className="flex max-w-5xl flex-col gap-6">
        <Link to="/collections" className={`${inlineLinkClass} flex items-center gap-1 text-sm`}>
          <ArrowLeft className="size-4" aria-hidden />
          All collections
        </Link>
        {query.isPending && (
          <output className="flex items-center gap-2 text-text-muted">
            <LoaderCircle className="size-5 animate-spin" aria-hidden />
            Loading the collection…
          </output>
        )}
        {query.isError && (
          <SectionError
            title="The collection could not be loaded"
            message={query.error.message}
            retrying={query.isFetching}
            onRetry={() => void query.refetch()}
          />
        )}
        {query.isSuccess && (
          <>
            <CollectionHeader apiBaseUrl={apiBaseUrl} detail={query.data} />
            <Tabs defaultValue="staging" className="gap-6">
              <TabsList>
                <TabsTrigger value="staging">Edit staging</TabsTrigger>
                <TabsTrigger value="compare">Published vs staging</TabsTrigger>
                <TabsTrigger value="history">History ({query.data.history.length})</TabsTrigger>
              </TabsList>
              <TabsContent
                value="staging"
                forceMount
                className="flex flex-col gap-6 data-[state=inactive]:hidden"
              >
                {codeLists.isError && (
                  <SectionError
                    title="The Directory code lists could not be loaded"
                    message={`${codeLists.error.message} The collection cannot be edited until they load.`}
                    retrying={codeLists.isFetching}
                    onRetry={() => void codeLists.refetch()}
                  />
                )}
                {codeLists.isPending && (
                  <output className="flex items-center gap-2 text-text-muted">
                    <LoaderCircle className="size-5 animate-spin" aria-hidden />
                    Loading the Directory code lists…
                  </output>
                )}
                {codeLists.isSuccess && (
                  <CollectionForm
                    key={query.data.id}
                    apiBaseUrl={apiBaseUrl}
                    detail={query.data}
                    codeLists={codeLists.data}
                  />
                )}
              </TabsContent>
              <TabsContent value="compare">
                <CollectionComparison detail={query.data} codeLists={codeLists.data} />
              </TabsContent>
              <TabsContent value="history">
                <CollectionHistory history={query.data.history} codeLists={codeLists.data} />
              </TabsContent>
            </Tabs>
          </>
        )}
      </div>
    </Content>
  )
}

function CollectionHeader({
  apiBaseUrl,
  detail,
}: {
  apiBaseUrl: string
  detail: CollectionDetail
}) {
  const name = stagingData(detail).name ?? detail.id
  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="flex flex-col gap-3">
          <ContentHeading className="mb-0">{name}</ContentHeading>
          <div className="flex flex-wrap items-center gap-2">
            <CollectionStatusBadge status={detail.status} />
            {detail.withdrawn && <WithdrawnBadge />}
          </div>
        </div>
        <WithdrawControl apiBaseUrl={apiBaseUrl} detail={detail} name={name} />
      </div>
      <Card>
        <CardContent>
          <RecordFacts detail={detail} />
        </CardContent>
      </Card>
      <StatusNotes detail={detail} />
    </div>
  )
}

function RecordFacts({ detail }: { detail: CollectionDetail }) {
  return (
    <dl className="grid grid-cols-1 gap-x-6 gap-y-2 text-sm md:grid-cols-[max-content_1fr]">
      <dt className="text-text-muted">ID</dt>
      <dd className="font-mono break-all">{detail.id}</dd>
      <dt className="text-text-muted">Biobank</dt>
      <dd className="font-mono break-all">{detail.biobankId}</dd>
      {detail.parentId && (
        <>
          <dt className="text-text-muted">Parent collection</dt>
          <dd>
            <Link
              to={collectionPath(detail.parentId)}
              className={`${inlineLinkClass} font-mono break-all`}
            >
              {detail.parentId}
            </Link>
          </dd>
        </>
      )}
      <dt className="text-text-muted">Published record imported</dt>
      <dd>{detail.importedAt ? formatDateTime(detail.importedAt) : 'Not in the Directory'}</dd>
      {detail.editedAt && (
        <>
          <dt className="text-text-muted">Staging last changed</dt>
          <dd>
            {formatDateTime(detail.editedAt)}
            {detail.editedBy && `, ${detail.editedBy}`}
          </dd>
        </>
      )}
    </dl>
  )
}

function StatusNotes({ detail }: { detail: CollectionDetail }) {
  return (
    <>
      {detail.status === 'NEW' && (
        <Alert>
          <AlertTitle>Created in the portal</AlertTitle>
          <AlertDescription>
            This collection exists only in staging. It is passed to the FHIR module but is not
            published in the Directory. Once the Directory has a collection with the same ID, its
            record becomes the published version.
          </AlertDescription>
        </Alert>
      )}
      {detail.status === 'REMOVED' && (
        <Alert variant="error">
          <AlertTitle>No longer in the Directory</AlertTitle>
          <AlertDescription>
            The last import did not find this collection in the Directory. It is not passed to the
            FHIR module.
          </AlertDescription>
        </Alert>
      )}
      {detail.withdrawnInDirectory && (
        <Alert variant="warning">
          <AlertTitle>Withdrawn in the Directory</AlertTitle>
          <AlertDescription>
            The published record is withdrawn, so the collection is not passed to the FHIR module.
            It can only be restored in the Directory.
          </AlertDescription>
        </Alert>
      )}
      {detail.withdrawnLocally && (
        <Alert variant="warning">
          <AlertTitle>Withdrawn in the portal</AlertTitle>
          <AlertDescription>
            The collection is not passed to the FHIR module until it is restored. The published
            Directory record is not changed.
          </AlertDescription>
        </Alert>
      )}
    </>
  )
}
