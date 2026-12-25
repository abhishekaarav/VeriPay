import { useCallback, useEffect, useRef, useState } from 'react'

export function useTask() {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const locked = useRef(false)
  const key = useRef(null)
  async function run(work) {
    if (locked.current) return
    locked.current = true
    setBusy(true)
    setError('')
    try {
      key.current ||= crypto.randomUUID()
      const result = await work(key.current)
      key.current = null
      return result
    } catch (e) {
      setError(e.message)
      if (e.status && e.status < 500) key.current = null
    } finally {
      locked.current = false
      setBusy(false)
    }
  }
  return { run, error, busy, setError }
}

export function useResource(loader) {
  const [state, set] = useState({ busy: true })
  const sequence = useRef(0)
  const reload = useCallback(async () => {
    const id = ++sequence.current
    try {
      const data = await loader()
      if (id === sequence.current) set({ data })
    } catch (e) {
      if (id === sequence.current) set({ error: e.message })
    }
  }, [loader])
  useEffect(() => { reload(); return () => { sequence.current++ } }, [reload])
  return { ...state, reload }
}
