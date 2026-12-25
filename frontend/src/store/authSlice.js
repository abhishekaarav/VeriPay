import { createSlice } from '@reduxjs/toolkit'
import { identity } from '@/services/apiClient'

const slice = createSlice({
  name: 'auth',
  initialState: { user: identity() },
  reducers: { sessionChanged(state, { payload }) { state.user = payload } },
})
export const { sessionChanged } = slice.actions
export default slice.reducer
