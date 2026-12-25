import { ORDERS } from '@/constants'
import { title } from '@/utils/format'

export default function Badge({ status }) {
  const color = ['BLOCKED','FAILED','DECLINED','REJECTED','CONFIRMED_FRAUD'].includes(status) ? 'red'
    : ['FLAGGED','OPEN','PENDING','PROCESSING'].includes(status) ? 'orange' : 'green'
  return <span className={'badge ' + color}>{ORDERS[status] || title(status)}</span>
}
