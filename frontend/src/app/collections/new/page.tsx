import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { ArrowLeft, LoaderCircle, TriangleAlert } from 'lucide-react'
import { Link, useNavigate } from 'react-router'

import {
  Alert,
  AlertDescription,
  AlertTitle,
  Button,
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
  Content,
  ContentHeading,
  Form,
  FormControl,
  FormDescription,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
  Input,
} from '@e-infra/design-system'
import { SectionError } from '@/components/section-error'
import { inlineLinkClass } from '@/lib/format'
import { CollectionFields } from '@/components/collections/collection-fields'
import {
  emptyFormValues,
  newCollectionFormSchema,
  serverFieldErrors,
  toCreate,
  type NewFormValues,
} from '@/modules/collection/form'
import {
  collectionPath,
  useCodeListsQuery,
  useCollectionsQuery,
  useCreateCollection,
} from '@/modules/collection/api'
import { type CodeLists } from '@/modules/collection/schema'

export function NewCollectionPage({ apiBaseUrl }: { apiBaseUrl: string }) {
  const codeLists = useCodeListsQuery(apiBaseUrl)
  const listing = useCollectionsQuery(apiBaseUrl)

  return (
    <Content>
      <div className="flex max-w-5xl flex-col gap-6">
        <Link to="/collections" className={`${inlineLinkClass} flex items-center gap-1 text-sm`}>
          <ArrowLeft className="size-4" aria-hidden />
          All collections
        </Link>
        <div className="flex flex-col gap-1">
          <ContentHeading className="mb-0">New collection</ContentHeading>
          <p className="text-sm text-text-muted">
            The collection is created in staging and passed to the FHIR module. It is not published
            in the Directory.
          </p>
        </div>
        {(codeLists.isPending || listing.isPending) && (
          <output className="flex items-center gap-2 text-text-muted">
            <LoaderCircle className="size-5 animate-spin" aria-hidden />
            Loading the Directory code lists…
          </output>
        )}
        {codeLists.isError && (
          <SectionError
            title="The Directory code lists could not be loaded"
            message={`${codeLists.error.message} A collection cannot be created until they load.`}
            retrying={codeLists.isFetching}
            onRetry={() => void codeLists.refetch()}
          />
        )}
        {listing.isError && (
          <SectionError
            title="The biobank could not be loaded"
            message={listing.error.message}
            retrying={listing.isFetching}
            onRetry={() => void listing.refetch()}
          />
        )}
        {codeLists.isSuccess && listing.isSuccess && (
          <NewCollectionForm
            apiBaseUrl={apiBaseUrl}
            biobankId={listing.data.biobankId}
            codeLists={codeLists.data}
          />
        )}
      </div>
    </Content>
  )
}

type NewCollectionFormProps = {
  apiBaseUrl: string
  biobankId: string
  codeLists: CodeLists
}

function NewCollectionForm({ apiBaseUrl, biobankId, codeLists }: NewCollectionFormProps) {
  const navigate = useNavigate()
  const form = useForm<NewFormValues>({
    resolver: zodResolver(newCollectionFormSchema),
    defaultValues: { ...emptyFormValues, idSuffix: '' },
  })
  const create = useCreateCollection(apiBaseUrl)
  const prefix = `${biobankId}:collection:`

  const submit = form.handleSubmit((values) => {
    create.mutate(toCreate(values), {
      onSuccess: (created) => void navigate(collectionPath(created.id)),
      onError: (error) => {
        for (const [field, message] of serverFieldErrors(error)) {
          form.setError(field, { type: 'server', message })
        }
      },
    })
  })

  return (
    <Form {...form}>
      <form noValidate onSubmit={(event) => void submit(event)} className="flex flex-col gap-6">
        <Card>
          <CardHeader>
            <CardTitle>Identifier</CardTitle>
            <CardDescription>
              The ID cannot be changed after the collection is created.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <FormField
              control={form.control}
              name="idSuffix"
              render={({ field }) => (
                <FormItem>
                  <FormLabel>
                    Collection ID
                    <span className="font-normal text-text-muted"> (required)</span>
                  </FormLabel>
                  <div className="flex flex-col gap-2 md:flex-row md:items-center">
                    <span className="font-mono text-sm break-all text-text-muted">{prefix}</span>
                    <FormControl>
                      <Input
                        {...field}
                        className="font-mono md:w-64"
                        autoComplete="off"
                        disabled={create.isPending}
                      />
                    </FormControl>
                  </div>
                  <FormDescription className="text-text-muted">
                    Use the ID the collection will have in the Directory, so the published record is
                    matched to it once it appears there.
                  </FormDescription>
                  <FormMessage />
                </FormItem>
              )}
            />
          </CardContent>
        </Card>

        <CollectionFields codeLists={codeLists} disabled={create.isPending} />

        {create.isError && serverFieldErrors(create.error).length === 0 && (
          <Alert variant="error">
            <TriangleAlert aria-hidden />
            <AlertTitle>The collection was not created</AlertTitle>
            <AlertDescription>{create.error.message}</AlertDescription>
          </Alert>
        )}
        {create.isError && serverFieldErrors(create.error).length > 0 && (
          <Alert variant="error">
            <TriangleAlert aria-hidden />
            <AlertTitle>The collection was not created</AlertTitle>
            <AlertDescription>Fix the fields marked below and try again.</AlertDescription>
          </Alert>
        )}

        <div className="flex flex-wrap items-center gap-3">
          <Button type="submit" disabled={create.isPending}>
            {create.isPending && <LoaderCircle className="animate-spin" aria-hidden />}
            {create.isPending ? 'Creating…' : 'Create collection'}
          </Button>
          <Button asChild variant="outline">
            <Link to="/collections">Cancel</Link>
          </Button>
        </div>
      </form>
    </Form>
  )
}
