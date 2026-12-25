import { api } from './apiClient'
export const notificationService = {
  list: () => api('/notifications?size=100'),
  read: id => api('/notifications/' + encodeURIComponent(id) + '/read', { method: 'PATCH' }),
}
