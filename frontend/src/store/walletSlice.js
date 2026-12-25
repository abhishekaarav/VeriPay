import { createSlice } from '@reduxjs/toolkit'
import { authService } from '@/services/authService'
import { walletService } from '@/services/walletService'
import { transactionService } from '@/services/transactionService'
import { notificationService } from '@/services/notificationService'
import { sessionChanged } from './authSlice'

const initialState = { profile: null, balance: null, history: [], notices: [], requests: [],
  problems: {}, pending: {}, sequence: 0 }
const loaders = {
  balance: walletService.get, profile: authService.profile, history: transactionService.history,
  notices: notificationService.list, requests: transactionService.requests,
}
const slice = createSlice({
  name: 'wallet',
  initialState,
  reducers: {
    start(state, { payload: { field, sequence } }) { state.pending[field] = sequence },
    end(state, { payload: { field, sequence, data, problem } }) {
      if (state.pending[field] !== sequence) return
      if (!problem) state[field] = data
      state.problems[field] = problem
      delete state.pending[field]
    },
  },
  extraReducers: builder => builder.addCase(sessionChanged, () => initialState),
})
let sequence = 0
export const refresh = (...keys) => dispatch => Promise.all((keys.length ? keys : Object.keys(loaders)).map(async field => {
  const ticket = { field, sequence: ++sequence }
  dispatch(slice.actions.start(ticket))
  try {
    const data = await loaders[field]()
    dispatch(slice.actions.end({ ...ticket, data }))
  } catch (error) {
    dispatch(slice.actions.end({ ...ticket, problem: error.message }))
  }
}))
export default slice.reducer
