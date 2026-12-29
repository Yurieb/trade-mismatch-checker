import { useState } from 'react'
import { createRun, getMismatches } from './api.js'
import BadRows from './BadRows.jsx'
import MismatchTable from './MismatchTable.jsx'
import UploadForm from './UploadForm.jsx'

export default function App() {
  const [run, setRun] = useState(null)
  const [mismatches, setMismatches] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)

  async function handleUpload(formData) {
    setLoading(true)
    setError(null)
    setRun(null)
    try {
      const newRun = await createRun(formData)
      setMismatches(await getMismatches(newRun.id))
      setRun(newRun)
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <main>
      <h1>Trade Mismatch Checker</h1>
      <p>Upload the bank and broker records to find the trades that don't match.</p>
      <UploadForm onUpload={handleUpload} loading={loading} />
      {error && <p className="error" role="alert">{error}</p>}
      {run && (
        <>
          <p className="success" role="status">
            Compared {run.bankFileName} with {run.brokerFileName} as of {run.asOf}. Saved as run {run.id}.
          </p>
          <BadRows badRows={run.badRows} />
          <h2>Mismatches ({mismatches.length})</h2>
          <MismatchTable mismatches={mismatches} />
        </>
      )}
    </main>
  )
}
