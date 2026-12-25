import { useDispatch, useSelector } from 'react-redux'
import { useNavigate } from 'react-router-dom'
import { setSession } from '@/services/apiClient'
import { sessionChanged } from '@/store/authSlice'
import { refresh } from '@/store/walletSlice'
import { announce, open, close } from '@/store/uiSlice'

export function useWallet() {
  const user = useSelector(s => s.auth.user)
  const wallet = useSelector(s => s.wallet)
  const dispatch = useDispatch()
  const navigate = useNavigate()
  return {
    ...wallet, user, navigate,
    load: (...keys) => dispatch(refresh(...keys)),
    toast: text => dispatch(announce(text)),
    show: (type, props) => dispatch(open({ type, ...props })),
    hide: () => dispatch(close()),
    enter(tokens, demo = false, target = '/') {
      dispatch(sessionChanged(setSession(tokens, demo)))
      navigate(target, { replace: true })
    },
  }
}
