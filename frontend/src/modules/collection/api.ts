import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { z } from 'zod'

import { useAuth } from '@/modules/auth/context'
import {
  type CollectionCreate,
  type CollectionDetail,
  type CollectionUpdate,
  type Contact,
  type FieldErrors,
  codeListsSchema,
  detailSchema,
  listingSchema,
} from '@/modules/collection/schema'

export class CollectionsError extends Error {
  readonly status: number
  readonly fieldErrors: FieldErrors

  constructor(message: string, status: number, fieldErrors: FieldErrors = {}) {
    super(message)
    this.name = 'CollectionsError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

const problemSchema = z.object({
  detail: z.string().optional(),
  errors: z.record(z.string(), z.string()).optional(),
})

async function toError(response: Response, action: string): Promise<CollectionsError> {
  if (response.status === 401) {
    return new CollectionsError(`You need to be signed in to ${action}.`, response.status)
  }
  if (response.status === 403) {
    return new CollectionsError(`You are not allowed to ${action}.`, response.status)
  }
  const problem = problemSchema.safeParse(await response.json().catch(() => null))
  const detail = problem.success ? problem.data.detail : undefined
  if (response.status === 400 && problem.success) {
    return new CollectionsError(
      detail ?? 'Some fields of the collection are invalid.',
      400,
      problem.data.errors as FieldErrors,
    )
  }
  return new CollectionsError(
    detail ?? `Could not ${action}: HTTP ${response.status}`,
    response.status,
  )
}

async function request<T>(
  fetchFn: typeof fetch,
  url: string,
  schema: z.ZodType<T>,
  action: string,
  init: RequestInit = {},
): Promise<T> {
  const response = await fetchFn(url, {
    ...init,
    headers: { Accept: 'application/json', ...init.headers },
  })
  if (!response.ok) {
    throw await toError(response, action)
  }
  const result = schema.safeParse(await response.json())
  if (!result.success) {
    throw new CollectionsError('The backend returned an invalid response.', response.status)
  }
  return result.data
}

function collectionUrl(apiBaseUrl: string, id: string) {
  return `${apiBaseUrl}/collections/${encodeURIComponent(id)}`
}

export function fetchCollections(apiBaseUrl: string, fetchFn: typeof fetch) {
  return request(fetchFn, `${apiBaseUrl}/collections`, listingSchema, 'load the collections')
}

export function importCollections(apiBaseUrl: string, fetchFn: typeof fetch) {
  return request(
    fetchFn,
    `${apiBaseUrl}/collections/import`,
    listingSchema,
    'import the collections',
    { method: 'POST' },
  )
}

export function fetchCollection(apiBaseUrl: string, id: string, fetchFn: typeof fetch) {
  return request(fetchFn, collectionUrl(apiBaseUrl, id), detailSchema, 'load the collection')
}

export function fetchCodeLists(apiBaseUrl: string, fetchFn: typeof fetch) {
  return request(
    fetchFn,
    `${apiBaseUrl}/collections/code-lists`,
    codeListsSchema,
    'load the Directory code lists',
  )
}

export function saveCollection(
  apiBaseUrl: string,
  id: string,
  update: CollectionUpdate,
  fetchFn: typeof fetch,
) {
  return request(fetchFn, collectionUrl(apiBaseUrl, id), detailSchema, 'save the collection', {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(update),
  })
}

export function createCollection(
  apiBaseUrl: string,
  collection: CollectionCreate,
  fetchFn: typeof fetch,
) {
  return request(fetchFn, `${apiBaseUrl}/collections`, detailSchema, 'create the collection', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(collection),
  })
}

export function withdrawCollection(
  apiBaseUrl: string,
  id: string,
  version: number,
  fetchFn: typeof fetch,
) {
  return request(
    fetchFn,
    `${collectionUrl(apiBaseUrl, id)}/withdraw?version=${version}`,
    detailSchema,
    'withdraw the collection',
    { method: 'POST' },
  )
}

export function restoreCollection(
  apiBaseUrl: string,
  id: string,
  version: number,
  fetchFn: typeof fetch,
) {
  return request(
    fetchFn,
    `${collectionUrl(apiBaseUrl, id)}/restore?version=${version}`,
    detailSchema,
    'restore the collection',
    { method: 'POST' },
  )
}

export function discardCollectionEdit(
  apiBaseUrl: string,
  id: string,
  version: number,
  fetchFn: typeof fetch,
) {
  return request(
    fetchFn,
    `${collectionUrl(apiBaseUrl, id)}/edit?version=${version}`,
    detailSchema,
    'discard the changes',
    { method: 'DELETE' },
  )
}

export const collectionsQueryKey = ['collections'] as const

export function collectionListQueryKey(apiBaseUrl: string) {
  return [...collectionsQueryKey, apiBaseUrl, 'list']
}

export function collectionQueryKey(apiBaseUrl: string, id: string) {
  return [...collectionsQueryKey, apiBaseUrl, 'detail', id]
}

export function codeListsQueryKey(apiBaseUrl: string) {
  return [...collectionsQueryKey, apiBaseUrl, 'code-lists']
}

export function collectionPath(id: string) {
  return `/collections/${encodeURIComponent(id)}`
}

export function contactName(contact: Contact) {
  return [contact.firstName, contact.lastName].filter(Boolean).join(' ') || contact.id
}

export function useCollectionsQuery(apiBaseUrl: string) {
  const { authFetch } = useAuth()
  return useQuery({
    queryKey: collectionListQueryKey(apiBaseUrl),
    queryFn: () => fetchCollections(apiBaseUrl, authFetch),
  })
}

export function useCollectionQuery(apiBaseUrl: string, id: string) {
  const { authFetch } = useAuth()
  return useQuery({
    queryKey: collectionQueryKey(apiBaseUrl, id),
    queryFn: () => fetchCollection(apiBaseUrl, id, authFetch),
  })
}

export function useCodeListsQuery(apiBaseUrl: string) {
  const { authFetch } = useAuth()
  return useQuery({
    queryKey: codeListsQueryKey(apiBaseUrl),
    queryFn: () => fetchCodeLists(apiBaseUrl, authFetch),
    staleTime: 60 * 60 * 1000,
  })
}

export function useImportCollections(apiBaseUrl: string) {
  const { authFetch } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => importCollections(apiBaseUrl, authFetch),
    onSuccess: (listing) => {
      queryClient.setQueryData(collectionListQueryKey(apiBaseUrl), listing)
      return queryClient.invalidateQueries({ queryKey: collectionsQueryKey })
    },
  })
}

function useStoreDetail(apiBaseUrl: string) {
  const queryClient = useQueryClient()
  return (detail: CollectionDetail) => {
    queryClient.setQueryData(collectionQueryKey(apiBaseUrl, detail.id), detail)
    return queryClient.invalidateQueries({ queryKey: collectionListQueryKey(apiBaseUrl) })
  }
}

export function useCreateCollection(apiBaseUrl: string) {
  const { authFetch } = useAuth()
  const store = useStoreDetail(apiBaseUrl)
  return useMutation({
    mutationFn: (collection: CollectionCreate) =>
      createCollection(apiBaseUrl, collection, authFetch),
    onSuccess: store,
  })
}

export function useSaveCollection(apiBaseUrl: string, id: string) {
  const { authFetch } = useAuth()
  const store = useStoreDetail(apiBaseUrl)
  return useMutation({
    mutationFn: (update: CollectionUpdate) => saveCollection(apiBaseUrl, id, update, authFetch),
    onSuccess: store,
  })
}

type VersionedAction = 'discard' | 'withdraw' | 'restore'

const actions = {
  discard: discardCollectionEdit,
  withdraw: withdrawCollection,
  restore: restoreCollection,
} satisfies Record<VersionedAction, unknown>

export function useCollectionAction(apiBaseUrl: string, id: string, action: VersionedAction) {
  const { authFetch } = useAuth()
  const store = useStoreDetail(apiBaseUrl)
  return useMutation({
    mutationFn: (version: number) => actions[action](apiBaseUrl, id, version, authFetch),
    onSuccess: store,
  })
}

export function useReloadCollection(apiBaseUrl: string, id: string) {
  const { authFetch } = useAuth()
  const queryClient = useQueryClient()
  return () =>
    queryClient.fetchQuery({
      queryKey: collectionQueryKey(apiBaseUrl, id),
      queryFn: () => fetchCollection(apiBaseUrl, id, authFetch),
      staleTime: 0,
    })
}
