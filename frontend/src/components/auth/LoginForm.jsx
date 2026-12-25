import { useState } from 'react'
import { Eye, EyeOff } from 'lucide-react'
import { Link } from 'react-router-dom'
import Button from '@/components/common/Button'
import { ErrorText } from '@/components/common/Loader'
import { authService } from '@/services/authService'
import { useWallet } from '@/hooks/useWallet'
import { useTask } from '@/hooks/useTask'
import GoogleOAuthButton from './GoogleOAuthButton'

export function Credentials({ creating = false }) {
  const [show, setShow] = useState(false)
  return <>
    <label>Email address<input name="email" type="email" autoComplete="email" placeholder="you@example.com" required maxLength={254}/></label>
    <label>Password<div className="relative">
      <input type={show ? 'text' : 'password'} name="password" autoComplete={creating ? 'new-password' : 'current-password'}
        placeholder={creating ? 'At least 8 characters' : 'Enter password'} required minLength={creating ? 8 : 1} maxLength={72}/>
      <button type="button" className="absolute right-3 top-5 text-muted" onClick={() => setShow(!show)} aria-label="Toggle password">
        {show ? <EyeOff size={18}/> : <Eye size={18}/>}
      </button>
    </div></label>
  </>
}

export default function LoginForm() {
  const { enter } = useWallet()
  const { run, busy, error } = useTask()
  function submit(e) {
    e.preventDefault()
    const data = Object.fromEntries(new FormData(e.currentTarget))
    run(async () => enter(await authService.login(data)))
  }
  return <div className="space-y-6">
    <h1>Welcome back</h1>
    <form className="stack" onSubmit={submit}>
      <Credentials/><ErrorText>{error}</ErrorText>
      <Button busy={busy} type="submit">Sign in</Button>
    </form>
    <GoogleOAuthButton />
    <p className="text-center text-muted">New to VeriPay? <Link className="link" to="/register">Create account</Link></p>
  </div>
}
