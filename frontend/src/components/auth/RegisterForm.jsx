import { Link } from 'react-router-dom'
import Button from '@/components/common/Button'
import { ErrorText } from '@/components/common/Loader'
import { authService } from '@/services/authService'
import { useWallet } from '@/hooks/useWallet'
import { useTask } from '@/hooks/useTask'
import { Credentials } from './LoginForm'
import GoogleOAuthButton from './GoogleOAuthButton'

export default function RegisterForm() {
  const { enter } = useWallet()
  const { run, busy, error } = useTask()
  function submit(e) {
    e.preventDefault()
    const { name, email, password, handle } = Object.fromEntries(new FormData(e.currentTarget))
    run(async () => {
      await authService.register({ name: name.trim(), email, password, vpa: handle ? handle + '@veripay' : undefined })
      enter(await authService.login({ email, password }), false, '/setup')
    })
  }
  return <div className="space-y-5">
    <h1>Create account</h1>
    <form onSubmit={submit} className="stack">
      <label>Full name<input name="name" required autoComplete="name" maxLength={80} placeholder="Your name"/></label>
      <Credentials creating/>
      <label>Wallet address <span className="text-muted">(optional)</span>
        <div className="relative">
          <input name="handle" className="pr-24" placeholder="Auto-generated" autoCapitalize="none"
            pattern="[a-z][a-z0-9]{2,31}" title="3–32 lowercase letters or digits, starting with a letter"/>
          <span className="absolute right-4 top-5 text-muted">@veripay</span>
        </div>
      </label>
      <ErrorText>{error}</ErrorText>
      <Button type="submit" busy={busy}>Create account</Button>
    </form>
    <GoogleOAuthButton />
    <p className="text-center text-muted">Have an account? <Link className="link" to="/login">Sign in</Link></p>
  </div>
}
