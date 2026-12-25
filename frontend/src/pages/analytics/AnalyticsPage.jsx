import SpendingLineChart from '@/components/analytics/SpendingLineChart'
import CategoryPieChart from '@/components/analytics/CategoryPieChart'

export default function AnalyticsPage() {
  return <div className="stack">
    <h1>Spending analytics</h1>
    <div className="activity-grid"><SpendingLineChart monthly/><CategoryPieChart/></div>
    <p className="text-muted">Totals include successful payments in your latest 100 transactions.</p>
  </div>
}
