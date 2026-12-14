import { Badge } from '../DashboardUI'

export function JobBadge({ status }) {
  const map = { COMPLETED:'success', PENDING:'warning', RETRY_WAIT:'warning', FAILED:'danger', DEAD:'danger', PROCESSING:'info' }
  return <Badge status={map[status] || 'neutral'} dot>{status}</Badge>
}
