import { useState } from 'react'
import { ShieldCheck } from 'lucide-react'
import { authService } from '@/services/authService'
import Button from '@/components/common/Button'
import { ErrorText } from '@/components/common/Loader'
import { useTask } from '@/hooks/useTask'
import { useWallet } from '@/hooks/useWallet'
import MpinPad from './MpinPad'
import OtpInput from './OtpInput'

export default function MpinSetup() {
  const [sent, setSent] = useState(false)
  const [otp, setOtp] = useState('')
  const [proof, setProof] = useState('')
  const [pin, setPin] = useState('')
  const [confirm, setConfirm] = useState('')
  const { busy, run, error } = useTask()
  const { user, load, navigate, toast } = useWallet()
  const send = () => run(async () => {
    const result = await authService.sendOtp()
    setSent(result.expiresInSeconds)
    setOtp('')
    setProof('')
  })
  function next(e) {
    e.preventDefault()
    if (!sent) return send()
    run(async () => {
      if (!proof) return setProof((await authService.verifyOtp(otp)).verificationId)
      if (pin !== confirm) throw new Error('MPINs must match.')
      await authService.setMpin(pin, proof)
      load('profile')
      toast('MPIN updated')
      navigate('/', { replace: true })
    })
  }
  return <form className="stack" onSubmit={next}>
    <span className="tint purple"><ShieldCheck/></span>
    <h1>{proof ? 'Choose an MPIN' : 'Secure your wallet'}</h1>
    {proof ? <>
      <MpinPad autoFocus label="New 4-digit MPIN" value={pin} onChange={setPin}/>
      <MpinPad label="Confirm MPIN" value={confirm} onChange={setConfirm}/>
    </> : sent ? <>
      <p className="text-muted">{user.demo ? 'Demo code: 123456.' : 'For local testing, find the OTP in the user-wallet-service logs.'} Valid for {sent} seconds.</p>
      <OtpInput autoFocus length={user.demo ? 6 : Number(import.meta.env.VITE_OTP_LENGTH || 6)} value={otp} onChange={setOtp}/>
    </> : <p className="text-muted">Verify a one-time code before setting the four-digit MPIN used to confirm payments.</p>}
    <ErrorText>{error}</ErrorText>
    <Button busy={busy} type="submit">{proof ? 'Save MPIN' : sent ? 'Verify OTP' : 'Send OTP'}</Button>
    {sent && <button className="link" type="button" disabled={busy} onClick={send}>Send a new code</button>}
    <button type="button" className="text-muted" onClick={() => navigate('/')}>Back to dashboard</button>
  </form>
}
