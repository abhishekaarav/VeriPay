import { useEffect, useState } from 'react'
import { Sparkles } from 'lucide-react'
import { aiService } from '@/services/aiService'
import { title } from '@/utils/format'
import Loader, { ErrorText } from '@/components/common/Loader'

const descriptions = {
  VELOCITY: 'Multiple payments were attempted in one minute.',
  AMOUNT_ANOMALY: 'The amount was much larger than this sender’s average.',
  NEW_DEVICE: 'The reported device changed.',
  LOCATION_JUMP: 'The reported location changed in a short interval.',
  ML_ANOMALY: 'IsolationForest found this combination of features unusual.',
}

export default function FraudExplainerPanel({ txId, risk }) {
  const [analysis, setAnalysis] = useState(null)
  const [error,setError] = useState('')
  const [language,setLanguage] = useState('ENGLISH')
  useEffect(() => {
    if (risk) return
    let ignore = false
    setAnalysis(null)
    setError('')
    aiService.explain(txId,language).then(result => { if (!ignore) setAnalysis(result) })
      .catch(e => { if (!ignore) setError(e.message) })
    return () => { ignore = true }
  }, [txId,risk,language])

  const result = risk || analysis
  return <div className="surface-inset space-y-3 text-sm">
    <div className="row gap-3"><strong className="flex items-center gap-2 text-brand"><Sparkles size={16}/>Risk explanation</strong>
      {!risk && <button className="link" onClick={() => setLanguage(language === 'ENGLISH' ? 'HINGLISH' : 'ENGLISH')}>{language === 'ENGLISH' ? 'Hinglish' : 'English'}</button>}
    </div>
    <ErrorText>{error}</ErrorText>
    {!error && !result && <Loader/>}
    {result && <>
      <div className="row"><strong>{title(result.decision)}</strong><b>{result.score}/100</b></div>
      <div className="h-1.5 overflow-hidden rounded-full bg-surface"><div className="h-full rounded-full bg-brand" style={{ width: result.score + '%' }}/></div>
      {risk ? <>
        <p>Rules {risk.ruleScore ?? risk.score}/100 · {risk.mlScore == null ? 'ML unavailable' : 'ML ' + risk.mlScore + '/100'}</p>
        {risk.reasons.map(reason => <p key={reason}>{descriptions[reason] || title(reason)}</p>)}
        {!!risk.mlFeatures?.length && <p>Top ML features: {risk.mlFeatures.map(title).join(', ')}</p>}
      </> : <p>{result.explanation}</p>}
    </>}
  </div>
}
