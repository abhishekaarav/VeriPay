import { GoogleLogin, GoogleOAuthProvider } from '@react-oauth/google'
import { DEMO_ENABLED, GOOGLE_ID } from '@/constants'
import { authService } from '@/services/authService'
import { useWallet } from '@/hooks/useWallet'
import { useTask } from '@/hooks/useTask'
import Button from '@/components/common/Button'
import { ErrorText } from '@/components/common/Loader'

export default function GoogleOAuthButton() {
  const { enter } = useWallet()
  const { run, error, setError } = useTask()
  if (!GOOGLE_ID && !DEMO_ENABLED) return null
  return <div className="space-y-4">
    <div className="flex items-center gap-3 text-xs text-muted"><hr className="grow"/>or<hr className="grow"/></div>
    {GOOGLE_ID ? <GoogleOAuthProvider clientId={GOOGLE_ID}>
      <GoogleLogin onSuccess={({ credential }) => run(async () => enter(await authService.google(credential)))}
        onError={() => setError('Google sign-in failed.')} />
    </GoogleOAuthProvider> : <Button className="w-full" variant="outline" onClick={() => enter(null, true)}>
      <span aria-hidden="true" className="text-lg font-bold text-blue-500">G</span>Continue with Google
      <span className="text-xs text-muted">Demo</span>
    </Button>}
    <ErrorText>{error}</ErrorText>
  </div>
}
