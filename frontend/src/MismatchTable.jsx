import { describeProblem } from './describeProblem.js'
import { formatEuros } from './formatEuros.js'
import HighlightedValue from './HighlightedValue.jsx'
import StatusButtons from './StatusButtons.jsx'
import { STATUS_LABELS } from './statuses.js'

function describeDays(days) {
  if (days === 0) return 'today'
  const count = Math.abs(days)
  const unit = count === 1 ? 'day' : 'days'
  return days > 0 ? `in ${count} ${unit}` : `${count} ${unit} ago`
}

function isDue(mismatch) {
  return mismatch.daysToSettlement <= 0 && mismatch.status !== 'FIXED'
}

/** Keeps the order from the API, which is most urgent first. */
export default function MismatchTable({ mismatches, onUpdate, onSelect, disabled }) {
  if (mismatches.length === 0) {
    return <p className="empty">No mismatches to show.</p>
  }
  return (
    <div className="table-scroll">
      <table className="mismatches">
        <thead>
          <tr>
            <th>Settles</th>
            <th>Trade</th>
            <th>Problem</th>
            <th>Bank</th>
            <th>Broker</th>
            <th>Likely cause</th>
            <th className="number">Money affected</th>
            <th>Status</th>
            <th>Update</th>
          </tr>
        </thead>
        <tbody>
          {mismatches.map((mismatch) => (
            <tr key={mismatch.id}>
              <td className="date-cell" data-label="Settles">
                {mismatch.settlementDate}
                <small className={isDue(mismatch) ? 'due' : undefined}>
                  {describeDays(mismatch.daysToSettlement)}
                </small>
              </td>
              <td className="trade-cell" data-label="Trade">
                <button type="button" className="link" onClick={() => onSelect(mismatch)}>
                  {mismatch.tradeRef}
                </button>
              </td>
              <td data-label="Problem">
                {describeProblem(mismatch)}
                {mismatch.note && <small className="note-preview">{mismatch.note}</small>}
              </td>
              <td data-label="Bank">
                <HighlightedValue value={mismatch.bankValue} other={mismatch.brokerValue} />
              </td>
              <td data-label="Broker">
                <HighlightedValue value={mismatch.brokerValue} other={mismatch.bankValue} />
              </td>
              <td data-label="Likely cause">{mismatch.cause}</td>
              <td className="number" data-label="Money affected">{formatEuros(mismatch.moneyAffected)}</td>
              <td data-label="Status">
                <span className={`status ${mismatch.status.toLowerCase()}`}>
                  {STATUS_LABELS[mismatch.status]}
                </span>
              </td>
              <td data-label="Update">
                <StatusButtons
                  mismatch={mismatch}
                  onChange={(id, status) => onUpdate(id, { status })}
                  disabled={disabled}
                />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
