import { configureStore } from '@reduxjs/toolkit'
import auth, { sessionChanged } from './authSlice'
import wallet from './walletSlice'
import ui from './uiSlice'

export const store = configureStore({ reducer: { auth, wallet, ui } })
window.addEventListener('session-ended', () => store.dispatch(sessionChanged(null)))
