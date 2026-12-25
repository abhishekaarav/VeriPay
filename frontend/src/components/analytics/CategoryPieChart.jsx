import { useState } from 'react'
import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts'
import { ChartPie } from 'lucide-react'
import { Empty } from '@/components/common/Loader'
import { CATEGORIES } from '@/constants'
import { monthKey, money, totals } from '@/utils/format'
import { useWallet } from '@/hooks/useWallet'

const palette = ['#6c59ef','#ff975b','#41c39f','#62a8fa']

export default function CategoryPieChart() {
  const { user, history } = useWallet()
  const [month,setMonth] = useState(monthKey(new Date()))
  const rows = history.filter(tx => monthKey(new Date(tx.createdAt)) === month)
  const groups = CATEGORIES.map((name, i) => ({
    name, color:palette[i], value: totals(rows.filter(tx => tx.category === name.toUpperCase()),user.id).spent,
  }))
  const { spent } = totals(rows, user.id)
  return <section className="panel">
    <div className="row flex-wrap gap-2">
      <h2>By category</h2>
      <input type="month" aria-label="Category month" className="!w-auto !py-1.5 !text-xs" max={monthKey(new Date())} value={month} onChange={e => setMonth(e.target.value)}/>
    </div>
    {!spent ? <Empty icon={ChartPie} title="No spending for this month"/> : <>
      <div className="relative h-56">
        <ResponsiveContainer initialDimension={{ width:320, height:224 }} height="100%" width="100%">
          <PieChart>
            <Pie data={groups} nameKey="name" dataKey="value" innerRadius="66%" outerRadius="87%" stroke="var(--surface)" strokeWidth={3} isAnimationActive={false}>
              {groups.map(g => <Cell key={g.name} fill={g.color}/>)}
            </Pie>
            <Tooltip formatter={money}/>
          </PieChart>
        </ResponsiveContainer>
        <div className="pointer-events-none absolute inset-0 grid place-content-center text-center"><span className="text-xs text-muted">Total spent</span><b>{money(spent)}</b></div>
      </div>
      <div className="space-y-3">{groups.map(g => <div key={g.name} className="row">
        <span className="flex items-center gap-2"><span style={{background:g.color}} className="size-3 rounded-full"/>{g.name}</span>
        <b>{money(g.value)}</b>
      </div>)}</div>
    </>}
  </section>
}
