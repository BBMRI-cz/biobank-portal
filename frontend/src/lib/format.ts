export const inlineLinkClass = 'text-link underline hover:no-underline'

const timeFormat = new Intl.DateTimeFormat(undefined, {
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
})

export function formatTime(date: Date): string {
  return timeFormat.format(date)
}
