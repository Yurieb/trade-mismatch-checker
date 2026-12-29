import { useState } from 'react'
import { createRun, createSampleRun, getMismatches, getSummary, updateStatus } from './api.js'
import Results from './Results.jsx'
import StartPage from './StartPage.jsx'

export default function App() {
  // The start page shows until there is a run
  const [run, setRun] = useState(null)
  const [mismatches, setMismatches] = useState([])
  const [summary, setSummary] = useState(null)
  // An empty filter shows every status
  const [filter, setFilter] = useState('')
  const [loading, setLoading] = useState(false)
  const [updating, setUpdating] = useState(false)
  const [error, setError] = useState(null)

  async function loadResults(runId, status) {
    const [newMismatches, newSummary] = await Promise.all([
      getMismatches(runId, status),
      getSummary(runId),
    ])
    setMismatches(newMismatches)
    setSummary(newSummary)
  }

  /** create is the API call that starts the run: an upload or the sample files. */
  async function startRun(create) {
    setLoading(true)
    setError(null)
    setFilter('')
    try {
      const newRun = await create()
      await loadResults(newRun.id, '')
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

  function startAgain() {
    setRun(null)
    setError(null)
  }

  function handleFilter(status) {
    return update(async () => {
      await loadResults(run.id, status)
      setFilter(status)
    })
  }

  function handleStatusChange(id, status) {
    return update(async () => {
      await updateStatus(id, status)
      // Load again, because the row may no longer match the filter
      await loadResults(run.id, filter)
    })
  }

  return (
    <>
      <header>
        <div className="page">
          <img src="/favicon.svg" alt="" width="28" height="28" />
          <b>Trade Mismatch Checker</b>
          <a href="https://github.com/Yurieb/trade-mismatch-checker">GitHub</a>
        </div>
      </header>
      <main className="page">
        {run ? (
          <Results
            run={run}
            summary={summary}
            mismatches={mismatches}
            filter={filter}
            updating={updating}
            error={error}
            onFilter={handleFilter}
            onStatusChange={handleStatusChange}
            onNew={startAgain}
          />
        ) : (
          <StartPage
            onUpload={(formData) => startRun(() => createRun(formData))}
            onSample={() => startRun(createSampleRun)}
            loading={loading}
            error={error}
          />
        )}
      </main>
    </>
  )
}
