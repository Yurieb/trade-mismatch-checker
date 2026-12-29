import { useEffect, useRef } from 'react'
import BadRows from './BadRows.jsx'
import MismatchTable from './MismatchTable.jsx'
import StatusFilter from './StatusFilter.jsx'
import Summary from './Summary.jsx'
import TradeDetails from './TradeDetails.jsx'

export default function Results({
  run, summary, mismatches, filter, selected, updating, error,
  onFilter, onUpdate, onSelect, onClose, onNew,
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
      {error && !selected && <p className="error" role="alert">{error}</p>}
      <Summary summary={summary} />
      <BadRows badRows={run.badRows} />
      <section className="card" aria-labelledby="mismatches">
        <div className="table-header">
          <h2 id="mismatches">Mismatches</h2>
          <span role="status">Showing {mismatches.length} of {summary.mismatches}</span>
          <StatusFilter value={filter} onChange={onFilter} disabled={updating} />
        </div>
        <p className="hint">
          Click a trade number to see both records. The settlement date is when the money and the
          shares change hands.
        </p>
        <MismatchTable
          mismatches={mismatches}
          onUpdate={onUpdate}
          onSelect={onSelect}
          disabled={updating}
        />
      </section>
      {selected && (
        <TradeDetails
          mismatch={selected}
          onUpdate={onUpdate}
          onClose={onClose}
          updating={updating}
          updateError={error}
        />
      )}
    </>
  )
}
