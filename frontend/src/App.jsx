import { useState } from 'react'
import { createRun, createSampleRun, getMismatches, updateStatus } from './api.js'
import BadRows from './BadRows.jsx'
import MismatchTable from './MismatchTable.jsx'
import StatusFilter from './StatusFilter.jsx'
import UploadForm from './UploadForm.jsx'

export default function App() {
  const [run, setRun] = useState(null)
  const [mismatches, setMismatches] = useState([])
  // An empty filter shows every status
  const [filter, setFilter] = useState('')
  const [loading, setLoading] = useState(false)
  const [updating, setUpdating] = useState(false)
  const [error, setError] = useState(null)

  /** create is the API call that starts the run: an upload or the sample files. */
  async function startRun(create) {
    setLoading(true)
    setError(null)
    setRun(null)
    setFilter('')
    try {
      const newRun = await create()
      setMismatches(await getMismatches(newRun.id, ''))
      setRun(newRun)
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  /** The controls are disabled while the work runs, so two requests can't overlap. */
  async function update(work) {
    setUpdating(true)
    setError(null)
    try {
      await work()
    } catch (e) {
      setError(e.message)
    } finally {
      setUpdating(false)
    }
  }

  function handleFilter(status) {
    return update(async () => {
      setMismatches(await getMismatches(run.id, status))
      setFilter(status)
    })
  }

  function handleStatusChange(id, status) {
    return update(async () => {
      await updateStatus(id, status)
      // Load again, because the row may no longer match the filter
      setMismatches(await getMismatches(run.id, filter))
    })
  }

  return (
    <main>
      <h1>Trade Mismatch Checker</h1>
      <p>Upload the bank and broker records to find the trades that don't match.</p>
      <UploadForm
        onUpload={(formData) => startRun(() => createRun(formData))}
        loading={loading}
        disabled={loading || updating}
      />
      <p className="sample">
        No files to hand?
        <button
          type="button"
          className="secondary"
          disabled={loading || updating}
          onClick={() => startRun(createSampleRun)}
        >
          Try it with sample data
        </button>
      </p>
      {error && <p className="error" role="alert">{error}</p>}
      {run && (
        <>
          <p className="success" role="status">
            Compared {run.bankFileName} with {run.brokerFileName} as of {run.asOf}. Saved as run {run.id}.
          </p>
          <BadRows badRows={run.badRows} />
          <h2>Mismatches ({mismatches.length})</h2>
          <StatusFilter value={filter} onChange={handleFilter} disabled={updating} />
          <MismatchTable
            mismatches={mismatches}
            onStatusChange={handleStatusChange}
            disabled={updating}
          />
        </>
      )}
    </main>
  )
}
