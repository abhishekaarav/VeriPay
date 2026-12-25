import { useId, useState } from 'react'
import { ImageUp } from 'lucide-react'
import { ErrorText } from '@/components/common/Loader'

export default function QrImageUpload({ decode }) {
  const id = 'upload-' + useId().replaceAll(':','')
  const [busy,setBusy] = useState(false)
  const [error,setError] = useState('')
  async function upload(e) {
    const file = e.target.files[0]
    e.target.value = ''
    if (!file) return
    if (!['image/png','image/jpeg'].includes(file.type) || file.size > 12*1024*1024) return setError('Choose a PNG or JPG under 12 MB.')
    setBusy(true)
    setError('')
    let reader
    try {
      const { Html5Qrcode } = await import('html5-qrcode')
      reader = new Html5Qrcode(id)
      const content = await reader.scanFile(file, false)
      decode(content)
    } catch { setError('No readable QR code. Try a clearer image or screenshot.') }
    finally { reader?.clear(); setBusy(false) }
  }
  return <div>
    <label className="upload-box">
      <ImageUp className="text-brand" size={32}/>
      <strong>{busy ? 'Reading…' : 'Upload QR image'}</strong>
      <span className="text-xs text-muted">PNG, JPG or screenshot · up to 12 MB</span>
      <input type="file" disabled={busy} accept="image/png,image/jpeg" className="sr-only" onChange={upload}/>
    </label>
    <div id={id} className="hidden"/>
    <ErrorText>{error}</ErrorText>
  </div>
}
