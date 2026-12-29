import { useState } from 'react'
import { createRun } from './api.js'
import UploadForm from './UploadForm.jsx'

export default function App() {
  const [run, setRun] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)

  async function handleUpload(formData) {
    setLoading(true)
    setError(null)
    setRun(null)
    try {
      setRun(await createRun(formData))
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
        <p className="success" role="status">
          Compared {run.bankFileName} with {run.brokerFileName} as of {run.asOf}. Saved as run {run.id}.
        </p>
      )}
    </main>
  )
}
