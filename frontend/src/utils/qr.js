import { amount } from './format.js'

export function parseQr(input) {
  const value = input.trim()
  let address = value, requested = ''
  if (/^upi:\/\/pay\?/i.test(value)) {
    const params = new URL(value).searchParams
    if (params.getAll('pa').length !== 1 || params.getAll('am').length > 1 || params.getAll('cu').length > 1 ||
        (params.has('cu') && params.get('cu') !== 'INR')) {
      throw new Error('Invalid UPI details. Use one VeriPay address and INR.')
    }
    address = params.get('pa')
    if (params.has('am')) requested = String(amount(params.get('am')))
  }
  if (!/^[a-z][a-z0-9]{2,31}@veripay$/i.test(address)) throw new Error('This QR does not contain a valid @veripay address.')
  return { vpa: address.toLowerCase(), amount: requested }
}

export function qrText(vpa, name, value) {
  const params = new URLSearchParams({ pa: vpa, pn: name, cu: 'INR' })
  if (value) params.set('am', amount(value).toFixed(2))
  return 'upi://pay?' + params
}
