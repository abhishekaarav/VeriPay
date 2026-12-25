import test from 'node:test'
import assert from 'node:assert/strict'
import { amount, money, canDispute, localDay, monthKey, totals } from '../src/utils/format.js'
import { parseQr, qrText } from '../src/utils/qr.js'

test('UPI address, optional amount and encoded name round trip', () => {
  const qr = qrText('priya@veripay', 'Priya & Co', '499.50')
  assert.deepEqual(parseQr(qr), { vpa:'priya@veripay', amount:'499.5' })
  assert.deepEqual(parseQr(' Ravi01@veripay '), { vpa:'ravi01@veripay', amount:'' })
  assert.deepEqual(parseQr(qrText('sam@veripay', 'Sam')), { vpa:'sam@veripay', amount:'' })
})

test('QR parser rejects unsupported schemes, payees, duplicates and invalid amounts', () => {
  for (const input of ['https://example.org', 'other@bank', 'upi://pay?am=1', 'a@veripay']) {
    assert.throws(() => parseQr(input))
  }
  for (const extra of ['cu=USD','cu=INR&cu=USD','am=0','am=-20','am=10&am=12','pa=xyz@veripay','am=abc']) {
    assert.throws(() => parseQr('upi://pay?pa=ravi@veripay&' + extra))
  }
})

test('INR inputs enforce precision and bounds', () => {
  assert.equal(amount('0.01'), 0.01)
  assert.equal(money(123456.5), '₹1,23,456.50')
  for (const value of ['10.001','1e3','-3','',0,501]) assert.throws(() => amount(value,500))
})

test('only completed transfers affect spending and income', () => {
  const row = (sender, amount, status = 'SUCCEEDED') => ({ sender, amount, status })
  assert.deepEqual(totals([row('self',0.1),row('self','0.20'),row('other',15),row('self',200,'FAILED'),
    row('other',1,'BLOCKED'),row('self',300,'PENDING'),row('self',200,'REFUNDED')], 'self'),
    { spent:0.3, received:15 })
})

test('day and month use local time across the year boundary', () => {
  const midnight = new Date(2026,0,1,0,1)
  assert.equal(localDay(midnight),'2026-01-01')
  assert.equal(monthKey(midnight),'2026-01')
})

test('dispute actions only appear for eligible outgoing payments', () => {
  for (const status of ['BLOCKED','FLAGGED','FAILED']) {
    const tx = { sender:'self',status }
    assert.equal(canDispute(tx,'self'),true)
    assert.equal(canDispute(tx,'other'),false)
  }
  assert.equal(canDispute({ sender:'self',status:'SUCCEEDED' },'self'),false)
})
