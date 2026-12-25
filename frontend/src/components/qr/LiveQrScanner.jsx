import { useEffect, useId, useRef, useState } from 'react'
import { Camera, Image } from 'lucide-react'
import { useWallet } from '@/hooks/useWallet'
import { parseQr } from '@/utils/qr'
import { ErrorText } from '@/components/common/Loader'
import Button from '@/components/common/Button'
import QrImageUpload from './QrImageUpload'

function CameraView({ decode }) {
  const id = 'camera-' + useId().replaceAll(':','')
  const video = useRef(null)
  const handler = useRef(decode)
  handler.current = decode
  const [started, setStarted] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    const preview = video.current
    let disposed = false, stream, reader, timer
    function stop() {
      clearTimeout(timer)
      stream?.getTracks().forEach(track => track.stop())
      preview.srcObject = null
    }

    async function start() {
      try {
        const { Html5Qrcode } = await import('html5-qrcode')
        if (disposed) return
        reader = new Html5Qrcode(id)
        stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: { ideal: 'environment' } }, audio:false })
        if (disposed) return stop()
        preview.srcObject = stream
        await preview.play()
        if (disposed) return stop()
        setStarted(true)
        const canvas = document.createElement('canvas')
        const size = Math.min(preview.videoWidth,preview.videoHeight)
        canvas.width = canvas.height = Math.min(size,720)
        const context = canvas.getContext('2d')

        async function scan() {
          if (disposed) return
          if (!document.hidden && preview.readyState >= 2) {
            context.drawImage(preview,(preview.videoWidth-size)/2,(preview.videoHeight-size)/2,
              size,size,0,0,canvas.width,canvas.height)
            const blob = await new Promise(resolve => canvas.toBlob(resolve,'image/jpeg',0.94))
            if (disposed) return
            if (blob) {
              const frame = new File([blob],'frame.jpg',{ type:blob.type })
              const result = await reader.scanFile(frame,false).catch(() => null)
              if (result && !disposed) handler.current(result)
            }
          }
          if (!disposed) timer = setTimeout(scan,250)
        }
        scan()
      } catch {
        stop()
        if (!disposed) setError('Camera unavailable. Allow camera access on localhost or HTTPS, or upload a screenshot.')
      }
    }
    start()
    return () => { disposed = true; stop() }
  }, [id])
  return <>
    <div id={id} className="hidden"/>
    <video ref={video} muted playsInline className={started ? 'aspect-square w-full rounded-2xl object-cover' : 'absolute size-px opacity-0'}/>
    {!started && !error && <p role="status" className="text-center text-muted">Starting camera…</p>}
    <ErrorText>{error}</ErrorText>
  </>
}

export default function LiveQrScanner() {
  const [camera, setCamera] = useState(true)
  const [error,setError] = useState('')
  const { show, balance } = useWallet()
  function decode(raw) {
    try {
      const qr = parseQr(raw)
      if (qr.vpa === balance?.vpa) throw new Error('This is your own QR. Choose a different wallet.')
      show('send',qr)
    } catch (err) { setError(err.message) }
  }
  return <div className="stack">
    <div className="grid grid-cols-2 gap-2">
      {[[true, Camera, 'Camera'], [false, Image, 'Upload image']].map(([active,Icon,title]) =>
        <Button key={title} variant={camera === active ? 'soft' : 'outline'} onClick={() => { setError(''); setCamera(active) }}>
          <Icon size={17}/>{title}
        </Button>)}
    </div>
    {camera ? <CameraView decode={decode}/> : <QrImageUpload decode={decode}/>}
    <ErrorText>{error}</ErrorText>
    <p className="text-sm text-muted">Scan a VeriPay QR to fill in payment details. Review them before entering your MPIN.</p>
    <button className="link justify-self-center" onClick={() => show('send')}>Enter address instead</button>
  </div>
}
