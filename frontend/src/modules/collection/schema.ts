import { z } from 'zod'

export const codeSchema = z.object({ name: z.string(), label: z.string() })

export const contactSchema = z.object({
  id: z.string(),
  firstName: z.string().nullable(),
  lastName: z.string().nullable(),
  email: z.string().nullable(),
})

export const collectionStatusSchema = z.enum(['NEW', 'SYNCED', 'EDITED', 'CONFLICT', 'REMOVED'])

export const collectionDataSchema = z.object({
  name: z.string().nullable(),
  acronym: z.string().nullable(),
  description: z.string().nullable(),
  url: z.string().nullable(),
  country: z.string().nullable(),
  contact: contactSchema.nullable(),
  types: z.array(z.string()),
  dataCategories: z.array(z.string()),
  orderOfMagnitude: z.string().nullable(),
  size: z.number().int().nullable(),
  numberOfDonors: z.number().int().nullable(),
  materials: z.array(z.string()),
  storageTemperatures: z.array(z.string()),
  sex: z.array(z.string()),
  ageLow: z.number().int().nullable(),
  ageHigh: z.number().int().nullable(),
  ageUnit: z.string().nullable(),
})

export const importResultSchema = z.object({
  at: z.iso.datetime({ offset: true }),
  successful: z.boolean(),
  count: z.number().int(),
  error: z.string().nullable(),
})

export const summarySchema = z.object({
  id: z.string(),
  name: z.string().nullable(),
  acronym: z.string().nullable(),
  orderOfMagnitude: z.string().nullable(),
  materials: z.array(z.string()),
  withdrawn: z.boolean(),
  status: collectionStatusSchema,
  editedBy: z.string().nullable(),
  editedAt: z.iso.datetime({ offset: true }).nullable(),
})

export const listingSchema = z.object({
  biobankId: z.string(),
  collections: z.array(summarySchema),
  lastImport: importResultSchema.nullable(),
})

export const fieldChangeSchema = z.object({ before: z.unknown(), after: z.unknown() })

export const historyEntrySchema = z.object({
  action: z.enum(['CREATE', 'EDIT', 'DISCARD', 'WITHDRAW', 'RESTORE']),
  changedBy: z.string(),
  changedAt: z.iso.datetime({ offset: true }),
  changes: z.record(z.string(), fieldChangeSchema),
})

export const detailSchema = z.object({
  id: z.string(),
  biobankId: z.string(),
  parentId: z.string().nullable(),
  withdrawn: z.boolean(),
  withdrawnInDirectory: z.boolean(),
  withdrawnLocally: z.boolean(),
  status: collectionStatusSchema,
  version: z.number().int(),
  directory: collectionDataSchema.nullable(),
  local: collectionDataSchema.nullable(),
  localBase: collectionDataSchema.nullable(),
  editedBy: z.string().nullable(),
  editedAt: z.iso.datetime({ offset: true }).nullable(),
  importedAt: z.iso.datetime({ offset: true }).nullable(),
  history: z.array(historyEntrySchema),
})

export const codeListsSchema = z.object({
  countries: z.array(codeSchema),
  types: z.array(codeSchema),
  dataCategories: z.array(codeSchema),
  ordersOfMagnitude: z.array(codeSchema),
  materials: z.array(codeSchema),
  storageTemperatures: z.array(codeSchema),
  sex: z.array(codeSchema),
  ageUnits: z.array(codeSchema),
  contacts: z.array(contactSchema),
})

export type Code = z.infer<typeof codeSchema>
export type Contact = z.infer<typeof contactSchema>
export type CollectionStatus = z.infer<typeof collectionStatusSchema>
export type CollectionData = z.infer<typeof collectionDataSchema>
export type CollectionSummary = z.infer<typeof summarySchema>
export type CollectionListing = z.infer<typeof listingSchema>
export type CollectionDetail = z.infer<typeof detailSchema>
export type HistoryEntry = z.infer<typeof historyEntrySchema>
export type CodeLists = z.infer<typeof codeListsSchema>

export type CollectionUpdate = {
  version: number
  name: string
  acronym: string
  description: string
  url: string
  country: string
  contactId: string
  types: string[]
  dataCategories: string[]
  orderOfMagnitude: string
  size: number | null
  numberOfDonors: number | null
  materials: string[]
  storageTemperatures: string[]
  sex: string[]
  ageLow: number | null
  ageHigh: number | null
  ageUnit: string
}

export type CollectionCreate = Omit<CollectionUpdate, 'version'> & { idSuffix: string }

export type CollectionField = Exclude<keyof CollectionUpdate, 'version'>
export type FieldErrors = Partial<Record<CollectionField | 'idSuffix', string>>
