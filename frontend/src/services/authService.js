import { api, post } from './apiClient'

const enter = (path, body) => api('/auth/' + path, { public: true, method: 'POST', body })
export const authService = {
  login: credentials => enter('login', credentials),
  register: payload => enter('register', payload),
  google: credential => enter('google', { credential }),
  profile: () => api('/auth/me'),
  sendOtp: () => post('/otp/send', {}),
  verifyOtp: otp => post('/otp/verify', { otp }),
  setMpin: (mpin, verificationId) => post('/mpin/set', { mpin, verificationId }),
  verifyMpin: mpin => post('/mpin/verify', { mpin }),
}
