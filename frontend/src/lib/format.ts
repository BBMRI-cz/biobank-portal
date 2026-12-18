export const inlineLinkClass = 'text-link underline hover:no-underline'

export const tableHeaderClass =
  'bg-surface [&_th]:font-semibold [&_th]:text-text-heading [&_tr]:border-b-2 [&_tr]:border-border-control [&_tr]:hover:bg-surface'

const timeFormat = new Intl.DateTimeFormat(undefined, {
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
})

export function formatTime(date: Date): string {
  return timeFormat.format(date)
}

const dateTimeFormat = new Intl.DateTimeFormat(undefined, {
  dateStyle: 'medium',
  timeStyle: 'short',
})

export function formatDateTime(value: string): string {
  return dateTimeFormat.format(new Date(value))
}
