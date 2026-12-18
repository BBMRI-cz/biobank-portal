import { useState, type Ref } from 'react'
import { Check, ChevronsUpDown, X } from 'lucide-react'

import {
  Badge,
  Button,
  Command,
  CommandEmpty,
  CommandGroup,
  CommandInput,
  CommandItem,
  CommandList,
  Popover,
  PopoverContent,
  PopoverTrigger,
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
  cn,
} from '@e-infra/design-system'
import { type Code } from '@/modules/collection/schema'

const NONE = '__none__'

type ControlProps = {
  id?: string
  ref?: Ref<HTMLButtonElement>
  'aria-describedby'?: string
  'aria-invalid'?: boolean
  onBlur?: () => void
  disabled?: boolean
}

type CodeSelectProps = ControlProps & {
  codes: Code[]
  value: string
  onChange: (value: string) => void
  optional?: boolean
  placeholder?: string
  className?: string
}

export function CodeSelect({
  codes,
  value,
  onChange,
  optional = false,
  placeholder = 'Choose…',
  className,
  disabled,
  ...control
}: CodeSelectProps) {
  return (
    <Select
      value={value === '' ? (optional ? NONE : '') : value}
      onValueChange={(next) => onChange(next === NONE ? '' : next)}
      disabled={disabled}
    >
      <SelectTrigger {...control} className={className || 'w-full md:w-96'}>
        <SelectValue placeholder={placeholder} />
      </SelectTrigger>
      <SelectContent>
        {optional && <SelectItem value={NONE}>Not specified</SelectItem>}
        {codes.map((code) => (
          <SelectItem key={code.name} value={code.name}>
            {code.label}
          </SelectItem>
        ))}
      </SelectContent>
    </Select>
  )
}

type CodeMultiSelectProps = ControlProps & {
  label: string
  codes: Code[]
  value: string[]
  onChange: (value: string[]) => void
}

export function CodeMultiSelect({
  label,
  codes,
  value,
  onChange,
  ...control
}: CodeMultiSelectProps) {
  const [open, setOpen] = useState(false)
  const labels = new Map(codes.map((code) => [code.name, code.label]))

  const { disabled } = control

  function toggle(name: string) {
    onChange(value.includes(name) ? value.filter((v) => v !== name) : [...value, name])
  }

  return (
    <div className="flex flex-col gap-2">
      <Popover open={open} onOpenChange={setOpen}>
        <PopoverTrigger asChild>
          <Button
            {...control}
            type="button"
            variant="outline"
            aria-haspopup="listbox"
            aria-expanded={open}
            className="w-full justify-between text-sm font-normal md:w-96"
          >
            {value.length === 0 ? (
              <span className="text-text-muted">Choose…</span>
            ) : (
              <span>{value.length} selected</span>
            )}
            <ChevronsUpDown className="opacity-60" aria-hidden />
          </Button>
        </PopoverTrigger>
        <PopoverContent className="w-80 p-0" align="start">
          <Command>
            <CommandInput placeholder={`Search ${label.toLowerCase()}…`} />
            <CommandList>
              <CommandEmpty>No match.</CommandEmpty>
              <CommandGroup>
                {codes.map((code) => {
                  const selected = value.includes(code.name)
                  return (
                    <CommandItem
                      key={code.name}
                      value={`${code.label} ${code.name}`}
                      onSelect={() => toggle(code.name)}
                      aria-selected={selected}
                    >
                      <Check
                        className={cn('size-4', selected ? 'opacity-100' : 'opacity-0')}
                        aria-hidden
                      />
                      {code.label}
                    </CommandItem>
                  )
                })}
              </CommandGroup>
            </CommandList>
          </Command>
        </PopoverContent>
      </Popover>
      {value.length > 0 && (
        <ul className="flex flex-wrap gap-2" aria-label={`Selected ${label.toLowerCase()}`}>
          {value.map((name) => (
            <li key={name}>
              <Badge variant="secondary" className="gap-1 pr-1">
                {labels.get(name) ?? name}
                <button
                  type="button"
                  disabled={disabled}
                  onClick={() => toggle(name)}
                  className="rounded-sm p-0.5 hover:bg-secondary-300"
                  aria-label={`Remove ${labels.get(name) ?? name}`}
                >
                  <X className="size-3" aria-hidden />
                </button>
              </Badge>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
