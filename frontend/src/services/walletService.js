import { api, post } from './apiClient'
export const walletService = {
  get: () => api('/wallet'),
  add: amount => post('/wallet/add-funds', { amount }),
}
