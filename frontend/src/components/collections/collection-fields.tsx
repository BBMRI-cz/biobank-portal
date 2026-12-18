import type { ReactNode } from 'react'
import { useFormContext } from 'react-hook-form'

import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
  FormControl,
  FormDescription,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
  Input,
  Textarea,
} from '@e-infra/design-system'
import { CodeMultiSelect, CodeSelect } from '@/components/collections/code-pickers'
import { fieldLabels, type FormValues } from '@/modules/collection/form'
import { contactName } from '@/modules/collection/api'
import { type Code, type CodeLists, type CollectionField } from '@/modules/collection/schema'

type StringField = {
  [K in keyof FormValues]: FormValues[K] extends string ? K : never
}[keyof FormValues]

type ListField = {
  [K in keyof FormValues]: FormValues[K] extends string[] ? K : never
}[keyof FormValues]

type FieldFrameProps = {
  name: CollectionField
  required?: boolean
  hint?: ReactNode
  publishedValue?: string | undefined
  children: ReactNode
}

function FieldFrame({ name, required, hint, publishedValue, children }: FieldFrameProps) {
  return (
    <FormItem>
      <FormLabel>
        {fieldLabels[name]}
        {required && <span className="font-normal text-text-muted"> (required)</span>}
      </FormLabel>
      <FormControl>{children}</FormControl>
      {(hint || publishedValue !== undefined) && (
        <FormDescription className="flex flex-col gap-1 text-text-muted">
          {hint && <span>{hint}</span>}
          {publishedValue !== undefined && (
            <span className="text-link">Published in the Directory: {publishedValue}</span>
          )}
        </FormDescription>
      )}
      <FormMessage />
    </FormItem>
  )
}

type CommonProps = {
  required?: boolean
  hint?: ReactNode
  published: Partial<Record<CollectionField, string>>
  disabled: boolean
}

function TextField({
  name,
  multiline,
  type,
  className,
  ...frame
}: CommonProps & {
  name: StringField
  multiline?: boolean
  type?: 'url' | 'number'
  className?: string
}) {
  const { control } = useFormContext<FormValues>()
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FieldFrame
          name={name}
          required={frame.required}
          hint={frame.hint}
          publishedValue={frame.published[name]}
        >
          {multiline ? (
            <Textarea {...field} rows={5} disabled={frame.disabled} />
          ) : (
            <Input
              {...field}
              type={type ?? 'text'}
              inputMode={type === 'number' ? 'numeric' : undefined}
              className={className}
              disabled={frame.disabled}
            />
          )}
        </FieldFrame>
      )}
    />
  )
}

function SelectField({
  name,
  codes,
  optional,
  className,
  ...frame
}: CommonProps & { name: StringField; codes: Code[]; optional?: boolean; className?: string }) {
  const { control } = useFormContext<FormValues>()
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FieldFrame
          name={name}
          required={frame.required}
          hint={frame.hint}
          publishedValue={frame.published[name]}
        >
          <CodeSelect
            ref={field.ref}
            codes={codes}
            value={field.value}
            onChange={field.onChange}
            onBlur={field.onBlur}
            optional={optional}
            className={className}
            disabled={frame.disabled}
          />
        </FieldFrame>
      )}
    />
  )
}

function MultiField({ name, codes, ...frame }: CommonProps & { name: ListField; codes: Code[] }) {
  const { control } = useFormContext<FormValues>()
  return (
    <FormField
      control={control}
      name={name}
      render={({ field }) => (
        <FieldFrame
          name={name}
          required={frame.required}
          hint={frame.hint}
          publishedValue={frame.published[name]}
        >
          <CodeMultiSelect
            ref={field.ref}
            label={fieldLabels[name]}
            codes={codes}
            value={field.value}
            onChange={field.onChange}
            onBlur={field.onBlur}
            disabled={frame.disabled}
          />
        </FieldFrame>
      )}
    />
  )
}

type CollectionFieldsProps = {
  codeLists: CodeLists
  published?: Partial<Record<CollectionField, string>>
  disabled?: boolean
}

export function CollectionFields({
  codeLists,
  published = {},
  disabled = false,
}: CollectionFieldsProps) {
  const common = { published, disabled }
  const contacts = codeLists.contacts.map((contact) => ({
    name: contact.id,
    label: contact.email ? `${contactName(contact)} (${contact.email})` : contactName(contact),
  }))

  return (
    <>
      <Card>
        <CardHeader>
          <CardTitle>Description</CardTitle>
        </CardHeader>
        <CardContent className="flex flex-col gap-6">
          <TextField {...common} name="name" required />
          <TextField {...common} name="acronym" className="md:w-64" />
          <TextField {...common} name="description" multiline required />
          <TextField {...common} name="url" type="url" />
          <SelectField {...common} name="country" codes={codeLists.countries} required />
          <SelectField
            {...common}
            name="contactId"
            codes={contacts}
            required
            hint="People linked to this biobank or its collections in the Directory."
          />
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Classification and size</CardTitle>
        </CardHeader>
        <CardContent className="flex flex-col gap-6">
          <MultiField {...common} name="types" codes={codeLists.types} required />
          <MultiField {...common} name="dataCategories" codes={codeLists.dataCategories} required />
          <SelectField
            {...common}
            name="orderOfMagnitude"
            codes={codeLists.ordersOfMagnitude}
            required
            hint="Of the number of samples, e.g. 100 – 1000."
          />
          <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
            <TextField
              {...common}
              name="size"
              type="number"
              hint="Must match the order of magnitude."
            />
            <TextField {...common} name="numberOfDonors" type="number" />
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Samples and donors</CardTitle>
        </CardHeader>
        <CardContent className="flex flex-col gap-6">
          <MultiField
            {...common}
            name="materials"
            codes={codeLists.materials}
            hint="Passed to the FHIR module as MIABIS material types."
          />
          <MultiField
            {...common}
            name="storageTemperatures"
            codes={codeLists.storageTemperatures}
          />
          <MultiField {...common} name="sex" codes={codeLists.sex} />
          <div className="grid grid-cols-1 gap-6 md:grid-cols-3">
            <TextField {...common} name="ageLow" type="number" />
            <TextField {...common} name="ageHigh" type="number" />
            <SelectField
              {...common}
              name="ageUnit"
              codes={codeLists.ageUnits}
              optional
              className="w-full"
            />
          </div>
        </CardContent>
      </Card>
    </>
  )
}
