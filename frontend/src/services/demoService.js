import { DEMO_ID as me, PEOPLE } from '@/constants'
import { money } from '@/utils/format'

const uuid = () => crypto.randomUUID()
const key = 'veripay-sample'
const now = () => new Date().toISOString()
const ago = days => new Date(Date.now() - days * 86400000).toISOString()
const vpaName = vpa => PEOPLE.find(person => person.vpa === vpa)?.name || vpa

function seed() {
  const entries = [
    ['Swiggy', 485, 'FOOD', 0.012], ['Priya Mehta', 3500, 'TRANSFER', 0.065, true],
    ['Amazon', 1299, 'SHOPPING', 0.23], ['Netflix', 649, 'BILLS', 0.92],
    ['Rohan Kapoor', 1500, 'TRANSFER', 1.3, true], ['Zomato', 358, 'FOOD', 1.8],
    ['Electricity', 2140, 'BILLS', 2.3], ['Ananya Rao', 750, 'TRANSFER', 3.04],
    ['Amazon', 3250, 'SHOPPING', 3.42, false, 'FLAGGED'], ['Rent', 3200, 'BILLS', 4.14],
    ['Vikram Das', 1540, 'TRANSFER', 5.1], ['Swiggy', 560, 'FOOD', 6.1],
    ['Karan Shah', 2500, 'TRANSFER', 6.2, true], ['Online store', 9600, 'SHOPPING', 7.5, false, 'BLOCKED'],
  ]
  for (let i = 0; i < 82; i++) {
    const n = [0, 1, 2, 3, 4, 5, 6][i % 7]
    const [name, , category, , income] = entries[n]
    entries.push([name, 150 + (i * 721 + 462) % 2530, category, i * 2.2 + 8, income])
  }
  const transactions = entries.map(([name, amount, category, days, income, status]) => {
    const other = PEOPLE.find(p => p.name === name)?.vpa || name.toLowerCase().replaceAll(' ', '') + '@veripay'
    return { id: uuid(), name, amount, category, status: status || 'SUCCEEDED', createdAt: ago(days),
      sender: income ? other : me, recipient: income ? me : other }
  })
  const requests = [{ id: uuid(), kind: 'COLLECT', description: 'Team lunch', payer: me,
    payee: 'rohan@veripay', status: 'PENDING', amount: 540 }]
  const notifications = ['Priya sent you ₹3,500.', 'Rohan requested ₹540 for team lunch.', 'One payment is under review.']
    .map((message, i) => ({ id: uuid(), message, createdAt: ago([0.065, 1, 3][i]), readAt: i < 2 ? null : ago(1) }))
  return { wallet: { balance: 48250.75, currency: 'INR', vpa: 'aarav@veripay' }, transactions,
    notifications, disputes: [], requests, splits: [], autopay: [] }
}

let db = JSON.parse(sessionStorage.getItem(key) || 'null') || seed()
let demoPin = '1234'
let challenge = null
const saved = new Map()
function save() {
  sessionStorage.setItem(key, JSON.stringify(db))
}
save()

function notify(message) {
  db.notifications.unshift({ id: uuid(), message, createdAt: now(), readAt: null })
}

function debit(data, id) {
  if (data.mpin !== demoPin) throw new Error('Incorrect demo MPIN.')
  if (data.vpa === db.wallet.vpa) throw new Error('Choose a different wallet.')
  if (data.amount > db.wallet.balance) throw new Error('Not enough demo funds.')
  db.wallet.balance = Math.round((db.wallet.balance - data.amount) * 100) / 100
  const tx = { id, name: vpaName(data.vpa), recipient: data.vpa, sender: me, amount: data.amount,
    status: 'SUCCEEDED', category: data.category || 'TRANSFER', createdAt: now() }
  db.transactions.unshift(tx)
  notify('Demo transfer of ' + money(data.amount) + ' completed.')
  return tx
}

function answer({ message, language }) {
  const hi = language === 'HINGLISH' || (!language && /mera|hai|kya|kaise|kitna/i.test(message))
  const text = (en, hn) => hi ? hn : en
  const balance = money(db.wallet.balance)
  const reply = /balance|wallet|paisa/i.test(message)
    ? text('Your demo wallet balance is ' + balance + '.', 'Aapka demo balance ' + balance + ' hai.')
    : /mpin|pin/i.test(message)
      ? text('Open Settings and choose Reset MPIN to verify an OTP.', 'Settings mein Reset MPIN chuno aur OTP verify karo.')
      : /spend|spent|kharch/i.test(message)
        ? text('Open Analytics to see spending by month and category.', 'Analytics mein month aur category ka kharcha dekho.')
        : /flag|block|dispute|refund/i.test(message)
          ? text('Open a flagged payment in Transactions to see its signals or raise a dispute.', 'Transactions mein payment kholo, signals dekho ya dispute raise karo.')
          : text('I can show your sample balance or help with MPIN and disputes. Sign in for live AI chat.', 'Demo balance, MPIN ya dispute ke baare mein poochho. Live AI ke liye sign in karo.')
  return { answer: reply, sources: [] }
}

function handle(path, { body, method = 'GET' }) {
  const [area, id, action] = path.slice(1).split('/')
  if (path === '/auth/me') return { name: 'Aarav Sharma', mpinSet: true }
  if (path === '/otp/send') return { expiresInSeconds: 300 }
  if (path === '/otp/verify') {
    if (body.otp !== '123456') throw new Error('Use the six-digit demo code.')
    challenge = uuid()
    return { verificationId: challenge }
  }
  if (path === '/mpin/set') {
    if (!challenge || challenge !== body.verificationId) throw new Error('Verify an OTP first.')
    demoPin = body.mpin
    challenge = null
    return null
  }
  if (path === '/wallet/add-funds') {
    db.wallet.balance = Math.round((db.wallet.balance + body.amount) * 100) / 100
    notify(money(body.amount) + ' added to your demo wallet.')
    return db.wallet
  }
  if (path === '/v1/ai/chat') return answer(body)
  if (path.startsWith('/v1/ai/fraud-explain/')) {
    const tx = db.transactions.find(t => t.id === path.split('/').pop())
    const blocked = tx.status === 'BLOCKED'
    return { decision: tx.status, score: blocked ? 92 : 46, signals: ['AMOUNT_ANOMALY'],
      explanation: blocked ? 'This demo payment was blocked after an unusual amount and device change.' :
        'This payment was larger than the usual demo purchases. It was held for review.' }
  }
  if (method === 'GET') {
    if (!id) return db[area]
    if (area === 'splits') return db.splits.filter(s => s.groupId === id)
    return db[area].find(t => t.id === id)
  }
  const newId = uuid()
  if (area === 'transactions') return debit(body, newId)
  if (area === 'notifications') {
    db.notifications.find(n => n.id === id).readAt = now()
    return null
  }
  if (action === 'cancel') {
    db.autopay.find(plan => plan.id === id).active = false
    return { status: 'CANCELLED' }
  }
  if (action) {
    const item = db[area].find(share => share.id === id)
    if (!item || item.status !== 'PENDING' || item.payer !== me) throw new Error('Already processed.')
    if (action === 'decline') {
      item.status = 'DECLINED'
      return item
    }
    const result = debit({ amount: item.amount, mpin: body.mpin, vpa: item.payee }, newId)
    item.status = 'PAID'
    return result
  }
  if (area === 'requests') db.requests.unshift({ ...body, id: newId, kind: 'COLLECT', status: 'PENDING', payer: body.payerVpa, payee: me })
  if (area === 'autopay') db.autopay.unshift({ ...body, id: newId, recipient: body.vpa, active: true })
  if (area === 'disputes') db.disputes.unshift({ ...body, id: newId, raisedBy: me, status: 'OPEN' })
  if (area === 'splits') {
    const members = [me, ...body.participantVpas]
    const cents = Math.round(body.amount * 100)
    if (cents < members.length) throw new Error('Each participant needs at least one paisa.')
    db.splits.unshift(...members.map((payer, i) => ({ payer, id: uuid(), kind: 'SPLIT', groupId: newId,
      amount: (Math.floor(cents / members.length) + Number(i < cents % members.length)) / 100,
      description: body.description, payee: me, status: i ? 'PENDING' : 'PAID' })))
  }
  return { id: newId, status: 'OPEN' }
}

export async function simulate(path, options) {
  if (options.key && saved.has(options.key)) return saved.get(options.key)
  const data = structuredClone(handle(path.split('?')[0], options))
  if (options.key) saved.set(options.key, data)
  save()
  return data
}
