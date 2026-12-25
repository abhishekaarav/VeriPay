import { useId, useState } from 'react'
import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { ArrowDownLeft, ArrowUpRight, ChevronDown } from 'lucide-react'
import { useWallet } from '@/hooks/useWallet'
import { localDay, money, monthKey, totals } from '@/utils/format'
import { ErrorText } from '@/components/common/Loader'

function points(rows, user, period) {
  return Array.from({ length: period === 'week' ? 7 : 6 }, (_, i) => {
    const now = new Date()
    if (period === 'week') now.setDate(now.getDate() - 6 + i)
    else now.setMonth(now.getMonth() - 5 + i, 1)
    const key = period === 'week' ? localDay : monthKey
    const day = rows.filter(tx => key(new Date(tx.createdAt)) === key(now))
    const name = now.toLocaleDateString('en-US', period === 'week' ? { weekday: 'short' } : { month: 'short' })
    return { name, ...totals(day, user) }
  })
}

const tick = { fill: 'var(--muted)', fontSize: 11, fontWeight: 500 }

export default function SpendingLineChart({ monthly = false }) {
  const { user, history, problems } = useWallet()
  const [period, setPeriod] = useState(monthly ? 'month' : 'week')
  const id = 'fill' + useId().replaceAll(':','')
  const data = points(history,user.id,period)
  const spent = data.reduce((sum,d) => sum + d.spent,0)
  const received = data.reduce((sum,d) => sum + d.received,0)
  const max = Math.max(100, ...data.map(d => d.spent))
  const unit = max > 2000 ? 1000 : max > 500 ? 500 : 100
  const peak = Math.ceil(max / unit) * unit
  return <section className="panel chart-panel">
    <div className="row gap-2">
      <h2>Spending overview</h2>
      <div className="period">
        <select aria-label="Spending period" value={period} onChange={e => setPeriod(e.target.value)}>
          <option value="week">Last 7 days</option>
          <option value="month">6 months</option>
        </select>
        <ChevronDown size={14}/>
      </div>
    </div>
    <ErrorText>{problems.history}</ErrorText>
    <div className="chart-total">{money(spent)}</div>
    <div className="text-[13px] text-muted">{period === 'week' ? 'Spent in the last 7 days' : 'Spent over 6 months'}</div>
    <div className="spending-chart">
      <ResponsiveContainer initialDimension={{ width:320, height:175 }} width="100%" height="100%" minWidth={1}>
        <AreaChart data={data} margin={{ top: 10, right: 15, left: 0, bottom: 0 }}>
          <defs><linearGradient id={id} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#7863ff" stopOpacity=".33"/><stop offset="100%" stopColor="#7863ff" stopOpacity=".01"/>
          </linearGradient></defs>
          <CartesianGrid vertical={false} stroke="var(--line)" strokeDasharray="4 4"/>
          <XAxis dataKey="name" axisLine={false} tickLine={false} tick={tick} dy={8} interval={0}/>
          <YAxis axisLine={false} tickLine={false} tick={tick} width={42} domain={[0,peak]} tickCount={5}
            tickFormatter={v => v >= 1000 ? '₹' + +(v/1000).toFixed(1) + 'k' : '₹' + Math.round(v)}/>
          <Tooltip contentStyle={{ background: 'var(--surface)', border: '1px solid var(--line)', borderRadius: 12 }}
            cursor={{ strokeDasharray:'3 3' }} formatter={v => [money(v),'Spent']}/>
          <Area dataKey="spent" type="monotone" stroke="var(--chart)" strokeWidth={3} fill={'url(#'+id+')'}
            dot={{ r: 3.5, strokeWidth: 2, fill: 'var(--surface)' }} activeDot={{r:6}} isAnimationActive={false}/>
        </AreaChart>
      </ResponsiveContainer>
    </div>
    <div className="grid grid-cols-2 border-t pt-5">
      {[[ArrowDownLeft, 'Money in', received, 'green'],[ArrowUpRight, 'Money out', spent, 'orange']].map(([Icon, label, total, color]) =>
        <div className="flow" key={label}><span className={'merchant ' + color}><Icon size={18}/></span>
          <div><div className="text-xs text-muted">{label}</div><strong className="text-[15px]">{money(total)}</strong></div>
        </div>)}
    </div>
  </section>
}
