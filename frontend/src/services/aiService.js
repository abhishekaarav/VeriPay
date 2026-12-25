import { api, post } from './apiClient'
export const aiService = {
  chat: (message, language) => post('/v1/ai/chat', { message, language: language || undefined }),
  explain: (id, language = 'ENGLISH') => api('/v1/ai/fraud-explain/' + id + '?language=' + language),
}
