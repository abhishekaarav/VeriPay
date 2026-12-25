import { Download } from 'lucide-react'
import Button from '@/components/common/Button'
import { useTask } from '@/hooks/useTask'
import { date, time, title } from '@/utils/format'
import { useWallet } from '@/hooks/useWallet'

export default function PdfReceiptButton({ tx }) {
  const { run, busy, error } = useTask()
  const { user } = useWallet()

  async function download() {
    const { jsPDF } = await import('jspdf')
    const pdf = new jsPDF({ unit: 'pt', format: 'a5' })
    const width = pdf.internal.pageSize.width
    pdf.setFillColor('#6451ed').rect(0,0,width,98,'F')
    pdf.setTextColor('#ffffff').setFont('helvetica','bold').setFontSize(22).text('VeriPay',30,42)
    pdf.setFont('helvetica','normal').setFontSize(11).text(user.demo ? 'SAMPLE RECEIPT - DEMO WALLET' : 'TRANSACTION RECEIPT',30,71)
    pdf.setTextColor('#171538').setFont('helvetica','bold').setFontSize(25)
      .text('INR ' + Number(tx.amount).toFixed(2),30,146)
    const fields = [
      ['Status', tx.status], ['Date', date(tx.createdAt) + '  ' + time(tx.createdAt)],
      ['Category', title(tx.category)], ['From', tx.sender], ['To', tx.recipient],
      ['Transaction ID', tx.id],
    ]
    fields.forEach(([key, value], i) => {
      const y = 190 + i * 48
      pdf.setTextColor('#77738b').setFont('helvetica','normal').setFontSize(10).text(key,30,y)
      pdf.setTextColor('#24213a').setFont('helvetica','bold').setFontSize(11).text(String(value),30,y+17)
    })
    pdf.setDrawColor('#dad8e6').line(30,489,width-30,489)
    pdf.setFont('helvetica','normal').setFontSize(10).text('Status at download time. Only successful transfers are settled.',30,516)
    pdf.save('VeriPay-' + tx.id + '.pdf')
  }
  return <div className="grid gap-2">
    <Button variant="soft" onClick={() => run(download)} busy={busy}><Download size={17}/>Download PDF receipt</Button>
    {error && <p role="alert" className="error-text">{error}</p>}
  </div>
}
