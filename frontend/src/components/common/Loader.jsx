import { LoaderCircle } from 'lucide-react'

export default function Loader({ label = 'Loading…' }) {
  return <div role="status" className="flex items-center justify-center gap-2 p-8 text-sm text-muted">
    <LoaderCircle className="animate-spin text-brand" size={20} />{label}
  </div>
}

export function ErrorText({ children, retry }) {
  if (!children) return null
  return <div role="alert" className="error-text">{children}
    {retry && <button type="button" className="ml-2 underline" onClick={retry}>Retry</button>}
  </div>
}

export function Empty({ icon: Icon, title, children }) {
  return <div className="mx-auto flex max-w-sm flex-col items-center gap-2 px-5 py-10 text-center text-muted">
    {Icon && <span className="tint purple mb-2"><Icon size={23} /></span>}
    <strong className="text-ink">{title}</strong>{children}
  </div>
}
