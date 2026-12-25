const format = new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2, minimumFractionDigits: 2 })
export const money = value => '₹' + format.format(Number(value))
export const compact = value => '₹' + Number(value).toLocaleString('en-IN', { maximumFractionDigits: 2 })
export const title = text => text?.slice(0, 1).toUpperCase() + text?.slice(1).toLowerCase().replaceAll('_', ' ')
export const date = value => new Date(value).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' })
export const time = value => new Date(value).toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit' })
export const shortId = id => id?.includes('@') || id?.length < 20 ? id : id?.slice(0, 8) + '…' + id?.slice(-4)
export const localDay = date => new Date(+date - date.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
export const monthKey = date => localDay(date).slice(0, 7)
export const person = (tx, user) => tx.sender === user ? tx.recipient : tx.sender
export const txName = (tx, user) => tx.name || shortId(person(tx, user))
export const canDispute = (tx, user) => tx.sender === user && ['FLAGGED','BLOCKED','FAILED'].includes(tx.status)
export const deviceInfo = () => ({
  device: (navigator.userAgentData?.platform || navigator.platform || 'web') + '-' + (navigator.userAgent.match(/Firefox|Edg|Chrome|Safari/)?.[0] || 'browser'),
  location: Intl.DateTimeFormat().resolvedOptions().timeZone || 'Unknown',
})
export function amount(value, max = 9999999999.99) {
  if (!/^\d+(\.\d{1,2})?$/.test(String(value)) || +value < 0.01 || +value > max) {
    throw new Error('Enter an amount from ₹0.01 to ' + compact(max) + ' with up to two decimal places.')
  }
  return Number(value)
}
export function totals(rows, user) {
  return rows.filter(t => t.status === 'SUCCEEDED').reduce((acc, t) => {
    const key = t.sender === user ? 'spent' : 'received'
    acc[key] = Math.round((acc[key] + Number(t.amount)) * 100) / 100
    return acc
  }, { spent: 0, received: 0 })
}
