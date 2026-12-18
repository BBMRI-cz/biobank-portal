import type { DirectoryStatus } from '@/modules/directory/api'

export type IntegrationItem = {
  id: string
  label: string
  done: boolean
  hint: string
  next?: { label: string; to: string }
}

function directoryHint({ status, checkedAt }: DirectoryStatus, directoryId: string) {
  switch (status) {
    case 'FOUND':
      return `Biobank ${directoryId} is listed in the BBMRI-ERIC Directory.`
    case 'NOT_FOUND':
      return `No biobank with ID ${directoryId} exists in the BBMRI-ERIC Directory.`
    case 'UNVERIFIED':
      return checkedAt
        ? 'The biobank could not be verified in the BBMRI-ERIC Directory.'
        : 'Not checked yet, or the Directory check is turned off.'
  }
}

export function integrationItems(
  directory: DirectoryStatus,
  directoryId: string,
  canEditSettings: boolean,
): IntegrationItem[] {
  const listed = directory.status === 'FOUND'
  return [
    {
      id: 'directory',
      label: 'Listed in the Directory',
      done: listed,
      hint: directoryHint(directory, directoryId),
      ...(!listed &&
        canEditSettings && {
          next: { label: 'Check the Directory settings', to: '/admin/settings' },
        }),
    },
  ]
}
