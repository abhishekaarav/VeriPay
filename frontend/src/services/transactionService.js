import { api, post } from './apiClient'
import { deviceInfo } from '@/utils/format'

export const transactionService = {
  history: () => api('/transactions'),
  get: id => api('/transactions/' + id),
  send: (payload, key) => post('/transactions/transfer', { ...payload, ...deviceInfo() }, key),
  requests: () => api('/requests'),
  request: (payload, key) => post('/requests', payload, key),
  decline: id => post('/requests/' + id + '/decline', undefined, crypto.randomUUID()),
  splits: () => api('/splits'),
  group: id => api('/splits/' + id),
  split: (payload, key) => post('/splits', payload, key),
  settle: (share, mpin, key) => post(share.kind === 'SPLIT' ? '/splits/' + share.id + '/settle' :
    '/requests/' + share.id + '/accept', { mpin, ...deviceInfo() }, key),
  schedules: () => api('/autopay'),
  autopay: (payload, key) => post('/autopay', payload, key),
  cancel: id => post('/autopay/' + id + '/cancel', undefined, crypto.randomUUID()),
  disputes: () => api('/disputes'),
  dispute: (payload, key) => post('/disputes', payload, key),
  reviewQueue: () => api('/disputes/admin'),
  reviewDispute: (id, decision, key) => post('/disputes/admin/' + id + '/review', { decision }, key),
  flagged: page => api('/fraud?page=' + page + '&size=25'),
  reviewFraud: (id, payload) => post('/fraud/' + id + '/review', payload),
}
