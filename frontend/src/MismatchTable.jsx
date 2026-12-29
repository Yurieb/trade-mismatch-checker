import { formatEuros } from './formatEuros.js'
import HighlightedValue from './HighlightedValue.jsx'
import StatusButtons from './StatusButtons.jsx'
import { STATUS_LABELS } from './statuses.js'

const PROBLEMS = {
  MISSING_FROM_BANK: 'Missing from bank file',
  MISSING_FROM_BROKER: 'Missing from broker file',
  DUPLICATE_IN_BANK: 'Duplicate in bank file',
  DUPLICATE_IN_BROKER: 'Duplicate in broker file',
}

function describeProblem(mismatch) {
  if (mismatch.type === 'FIELD_DIFFERENT') {
    return `Different ${mismatch.field.replace('_', ' ')}`
  }
  return PROBLEMS[mismatch.type]
}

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
export default function MismatchTable({ mismatches, onStatusChange, disabled }) {
  if (mismatches.length === 0) {
    return <p className="empty">No mismatches to show.</p>
  }
  return (
    <div className="table-scroll">
      <table>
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
              <td className="date-cell">
                {mismatch.settlementDate}
                <small className={isDue(mismatch) ? 'due' : undefined}>
                  {describeDays(mismatch.daysToSettlement)}
                </small>
              </td>
              <td><b>{mismatch.tradeRef}</b></td>
              <td>{describeProblem(mismatch)}</td>
              <td>
                <HighlightedValue value={mismatch.bankValue} other={mismatch.brokerValue} />
              </td>
              <td>
                <HighlightedValue value={mismatch.brokerValue} other={mismatch.bankValue} />
              </td>
              <td>{mismatch.cause}</td>
              <td className="number">{formatEuros(mismatch.moneyAffected)}</td>
              <td>
                <span className={`status ${mismatch.status.toLowerCase()}`}>
                  {STATUS_LABELS[mismatch.status]}
                </span>
              </td>
              <td>
                <StatusButtons mismatch={mismatch} onChange={onStatusChange} disabled={disabled} />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
