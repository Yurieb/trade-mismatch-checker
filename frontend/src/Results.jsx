import { useEffect, useRef } from 'react'
import BadRows from './BadRows.jsx'
import MismatchTable from './MismatchTable.jsx'
import StatusFilter from './StatusFilter.jsx'
import Summary from './Summary.jsx'

export default function Results({
  run, summary, mismatches, filter, updating, error, onFilter, onStatusChange, onNew,
}) {
  const heading = useRef(null)

  // Moves to the top and tells screen readers that the page has changed
  useEffect(() => heading.current.focus(), [])

  return (
    <>
      <div className="results-header">
        <div>
          <h1 ref={heading} tabIndex={-1}>Comparison results</h1>
          <p>{run.bankFileName} and {run.brokerFileName}, as of {run.asOf}</p>
        </div>
        <button type="button" className="secondary" disabled={updating} onClick={onNew}>
          New comparison
        </button>
      </div>
      {error && <p className="error" role="alert">{error}</p>}
      <Summary summary={summary} />
      <BadRows badRows={run.badRows} />
      <section className="card" aria-labelledby="mismatches">
        <div className="table-header">
          <h2 id="mismatches">Mismatches</h2>
          <span role="status">Showing {mismatches.length} of {summary.mismatches}</span>
          <StatusFilter value={filter} onChange={onFilter} disabled={updating} />
        </div>
        <MismatchTable mismatches={mismatches} onStatusChange={onStatusChange} disabled={updating} />
      </section>
    </>
  )
}
