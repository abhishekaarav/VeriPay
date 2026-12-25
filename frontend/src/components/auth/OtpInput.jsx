import { DigitInput } from './MpinPad'
export default function OtpInput({ length = 6, ...props }) {
  return <DigitInput length={length} label="One-time password" {...props} />
}
