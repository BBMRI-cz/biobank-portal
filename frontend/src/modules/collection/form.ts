import { z } from 'zod'

import { CollectionsError, contactName } from '@/modules/collection/api'
import {
  type CodeLists,
  type CollectionCreate,
  type CollectionData,
  type CollectionDetail,
  type CollectionField,
  type CollectionUpdate,
} from '@/modules/collection/schema'

const requiredText = z.string().trim().min(1, 'Required')
const wholeNumber = (message: string, min?: number) =>
  z
    .string()
    .trim()
    .refine((text) => text === '' || /^-?\d+$/.test(text), 'Enter a whole number')
    .refine((text) => min === undefined || text === '' || Number(text) >= min, message)

export const collectionFormSchema = z
  .object({
    name: requiredText,
    acronym: z.string().trim(),
    description: requiredText,
    url: z
      .string()
      .trim()
      .refine(
        (url) => url === '' || /^https?:\/\/\S+$/.test(url),
        'Must be an http:// or https:// URL',
      ),
    country: z.string().min(1, 'Required'),
    contactId: z.string().min(1, 'Required'),
    types: z.array(z.string()).min(1, 'Choose at least one'),
    dataCategories: z.array(z.string()).min(1, 'Choose at least one'),
    orderOfMagnitude: z.string().min(1, 'Required'),
    size: wholeNumber('Must not be negative', 0),
    numberOfDonors: wholeNumber('Must not be negative', 0),
    materials: z.array(z.string()),
    storageTemperatures: z.array(z.string()),
    sex: z.array(z.string()),
    ageLow: wholeNumber('Enter a whole number'),
    ageHigh: wholeNumber('Enter a whole number'),
    ageUnit: z.string(),
  })
  .superRefine((values, context) => {
    if ((values.ageLow !== '' || values.ageHigh !== '') && values.ageUnit === '') {
      context.addIssue({
        code: 'custom',
        path: ['ageUnit'],
        message: 'Required when an age is given',
      })
    }
    if (
      values.ageLow !== '' &&
      values.ageHigh !== '' &&
      Number(values.ageLow) > Number(values.ageHigh)
    ) {
      context.addIssue({
        code: 'custom',
        path: ['ageHigh'],
        message: 'Must not be lower than the lowest age',
      })
    }
    if (
      /^\d+$/.test(values.size) &&
      /^\d+$/.test(values.orderOfMagnitude) &&
      Math.max(values.size.length - 1, 0) !== Number(values.orderOfMagnitude)
    ) {
      context.addIssue({
        code: 'custom',
        path: ['size'],
        message: 'Does not match the order of magnitude',
      })
    }
  })

export const newCollectionFormSchema = collectionFormSchema.and(
  z.object({
    idSuffix: z
      .string()
      .trim()
      .min(1, 'Required')
      .regex(
        /^[A-Za-z0-9][A-Za-z0-9._-]{0,63}$/,
        "Use up to 64 letters, digits, '.', '_' or '-', starting with a letter or digit",
      ),
  }),
)

export type FormValues = z.input<typeof collectionFormSchema>
export type NewFormValues = z.input<typeof newCollectionFormSchema>

export const fieldLabels: Record<CollectionField, string> = {
  name: 'Name',
  acronym: 'Acronym',
  description: 'Description',
  url: 'Website',
  country: 'Country',
  contactId: 'Contact person',
  types: 'Collection types',
  dataCategories: 'Data categories',
  orderOfMagnitude: 'Order of magnitude',
  size: 'Number of samples',
  numberOfDonors: 'Number of donors',
  materials: 'Material types',
  storageTemperatures: 'Storage temperatures',
  sex: 'Sex',
  ageLow: 'Lowest age',
  ageHigh: 'Highest age',
  ageUnit: 'Age unit',
}

const dataKeys: Record<string, CollectionField> = { contact: 'contactId' }

export function fieldOfDataKey(key: string): CollectionField | undefined {
  return dataKeys[key] ?? (key in fieldLabels ? (key as CollectionField) : undefined)
}

const numberText = (value: number | null) => (value === null ? '' : String(value))

export function toFormValues(data: CollectionData): FormValues {
  return {
    name: data.name ?? '',
    acronym: data.acronym ?? '',
    description: data.description ?? '',
    url: data.url ?? '',
    country: data.country ?? '',
    contactId: data.contact?.id ?? '',
    types: data.types,
    dataCategories: data.dataCategories,
    orderOfMagnitude: data.orderOfMagnitude ?? '',
    size: numberText(data.size),
    numberOfDonors: numberText(data.numberOfDonors),
    materials: data.materials,
    storageTemperatures: data.storageTemperatures,
    sex: data.sex,
    ageLow: numberText(data.ageLow),
    ageHigh: numberText(data.ageHigh),
    ageUnit: data.ageUnit ?? '',
  }
}

export const emptyFormValues: FormValues = {
  name: '',
  acronym: '',
  description: '',
  url: '',
  country: '',
  contactId: '',
  types: [],
  dataCategories: [],
  orderOfMagnitude: '',
  size: '',
  numberOfDonors: '',
  materials: [],
  storageTemperatures: [],
  sex: [],
  ageLow: '',
  ageHigh: '',
  ageUnit: '',
}

const toNumber = (text: string) => (text.trim() === '' ? null : Number(text.trim()))

function toFields(values: FormValues): Omit<CollectionUpdate, 'version'> {
  return {
    ...values,
    size: toNumber(values.size),
    numberOfDonors: toNumber(values.numberOfDonors),
    ageLow: toNumber(values.ageLow),
    ageHigh: toNumber(values.ageHigh),
  }
}

export function toUpdate(values: FormValues, version: number): CollectionUpdate {
  return { ...toFields(values), version }
}

export function toCreate(values: NewFormValues): CollectionCreate {
  return { ...toFields(values), idSuffix: values.idSuffix.trim() }
}

function label(codes: { name: string; label: string }[], name: string) {
  return codes.find((code) => code.name === name)?.label ?? name
}

function labels(codes: { name: string; label: string }[], names: string[]) {
  return names.length === 0 ? '—' : names.map((name) => label(codes, name)).join(', ')
}

export function displayValue(
  field: CollectionField,
  data: CollectionData,
  codeLists: CodeLists | undefined,
): string {
  const codes = (list: keyof Omit<CodeLists, 'contacts'>) => codeLists?.[list] ?? []
  const text = (value: string | number | null) =>
    value === null || value === '' ? '—' : String(value)
  switch (field) {
    case 'contactId':
      return data.contact ? contactName(data.contact) : '—'
    case 'country':
      return data.country ? label(codes('countries'), data.country) : '—'
    case 'orderOfMagnitude':
      return data.orderOfMagnitude ? label(codes('ordersOfMagnitude'), data.orderOfMagnitude) : '—'
    case 'ageUnit':
      return data.ageUnit ? label(codes('ageUnits'), data.ageUnit) : '—'
    case 'types':
      return labels(codes('types'), data.types)
    case 'dataCategories':
      return labels(codes('dataCategories'), data.dataCategories)
    case 'materials':
      return labels(codes('materials'), data.materials)
    case 'storageTemperatures':
      return labels(codes('storageTemperatures'), data.storageTemperatures)
    case 'sex':
      return labels(codes('sex'), data.sex)
    default:
      return text(data[field])
  }
}

function rawValue(field: CollectionField, data: CollectionData) {
  return JSON.stringify(field === 'contactId' ? (data.contact?.id ?? null) : data[field])
}

export function changedFields(before: CollectionData, after: CollectionData): CollectionField[] {
  return (Object.keys(fieldLabels) as CollectionField[]).filter(
    (field) => rawValue(field, before) !== rawValue(field, after),
  )
}

export function serverFieldErrors(error: unknown): [keyof NewFormValues, string][] {
  if (!(error instanceof CollectionsError) || error.status !== 400) {
    return []
  }
  return Object.entries(error.fieldErrors).flatMap(([field, message]) =>
    message
      ? [[field as keyof NewFormValues, message.charAt(0).toUpperCase() + message.slice(1)]]
      : [],
  )
}

export function isStale(error: unknown) {
  return error instanceof CollectionsError && error.status === 409
}

export function stagingData(detail: CollectionDetail): CollectionData {
  const data = detail.local ?? detail.directory
  if (!data) {
    throw new Error(`Collection ${detail.id} has neither published nor staging values`)
  }
  return data
}
