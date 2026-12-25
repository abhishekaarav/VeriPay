export const DEMO_ENABLED = import.meta.env.VITE_ENABLE_DEMO !== 'false'
export const GOOGLE_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID?.trim()
export const CATEGORIES = ['Transfer', 'Food', 'Bills', 'Shopping']
export const VPA_PATTERN = '[a-z][a-z0-9]{2,31}@veripay'
export const ACTIONS = { send: 'Send money', request: 'Request money', split: 'Split a bill', autopay: 'Schedule AutoPay' }
export const ORDERS = { FLAGGED: 'Flagged', BLOCKED: 'Blocked', FAILED: 'Failed', PENDING: 'Pending', SUCCEEDED: 'Completed', REFUNDED: 'Refunded' }
export const DEMO_ID = 'demo-user'
export const PEOPLE = [
  ['Priya Mehta', 'priya'], ['Rohan Kapoor', 'rohan'], ['Ananya Rao', 'ananya'],
  ['Karan Shah', 'karan'], ['Neha Patel', 'neha'], ['Vikram Das', 'vikram'],
].map(([name, id], index) => ({ name, id, vpa: id + '@veripay', index }))
