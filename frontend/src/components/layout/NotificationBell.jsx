import { Bell, CheckCheck, Dot } from 'lucide-react'
import { notificationService } from '@/services/notificationService'
import { useWallet } from '@/hooks/useWallet'
import { useTask } from '@/hooks/useTask'
import { date, time } from '@/utils/format'
import { Empty, ErrorText } from '@/components/common/Loader'

export default function NotificationBell() {
  const { notices, show } = useWallet()
  const unread = notices.filter(n => !n.readAt).length
  return <button className="icon-btn head-btn relative" aria-label={'Notifications, ' + unread + ' unread'} onClick={() => show('notices')}>
    <Bell size={20}/>{unread > 0 && <span className="counter">{unread > 99 ? '99+' : unread}</span>}
  </button>
}

export function NotificationList() {
  const { notices, load, problems } = useWallet()
  const { error, run, busy } = useTask()
  const unread = notices.filter(n => !n.readAt)
  const read = items => run(async () => {
    try {
      for (const item of items) {
        await notificationService.read(item.id)
        if (items.length > 5) await new Promise(r => setTimeout(r, 250))
      }
    } finally { await load('notices') }
  })
  return <div className="stack">
    <ErrorText retry={() => load('notices')}>{error || problems.notices}</ErrorText>
    {unread.length > 0 && <button disabled={busy} onClick={() => read(unread)} className="link justify-self-start"><CheckCheck size={16}/>Mark all as read</button>}
    {!notices.length && !problems.notices && <Empty icon={Bell} title="You're all caught up"/>}
    <div className="divide-y">
      {notices.map(n => <div key={n.id} className="flex gap-2 py-4">
        <Dot size={24} strokeWidth={5} className={n.readAt ? 'text-muted' : 'text-brand'}/>
        <div className="min-w-0 flex-1">
          <p className={n.readAt ? 'text-muted' : 'font-semibold'}>{n.message}</p>
          <div className="row mt-2 flex-wrap gap-2 text-xs"><span className="text-muted">{date(n.createdAt)} · {time(n.createdAt)}</span>
            {!n.readAt && <button className="link" disabled={busy} onClick={() => read([n])}>Mark as read</button>}
          </div>
        </div>
      </div>)}
    </div>
  </div>
}
