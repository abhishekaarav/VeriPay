import { createSlice } from '@reduxjs/toolkit'
import { sessionChanged } from './authSlice'

const slice = createSlice({
  name: 'ui',
  initialState: { theme: localStorage.getItem('veripay-theme') || 'light', toast: '', popup: null },
  reducers: {
    toggleTheme(state) { state.theme = state.theme === 'light' ? 'dark' : 'light' },
    announce(state, { payload }) { state.toast = payload },
    open(state, { payload }) { state.popup = typeof payload === 'string' ? { type: payload } : payload },
    close(state) { state.popup = null },
  },
  extraReducers: builder => builder.addCase(sessionChanged, state => { state.popup = null; state.toast = '' }),
})
export const { toggleTheme, announce, open, close } = slice.actions
export default slice.reducer
