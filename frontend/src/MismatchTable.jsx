import HighlightedValue from './HighlightedValue.jsx'
import StatusButtons from './StatusButtons.jsx'
import { STATUS_LABELS } from './statuses.js'

const PROBLEMS = {
  MISSING_FROM_BANK: 'Missing from bank file',
  MISSING_FROM_BROKER: 'Missing from broker file',
  DUPLICATE_IN_BANK: 'Duplicate in bank file',
  DUPLICATE_IN_BROKER: 'Duplicate in broker file',
}

const euros = new Intl.NumberFormat('en-IE', { style: 'currency', currency: 'EUR' })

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

/** Keeps the order from the API, which is most urgent first. */
export default function MismatchTable({ mismatches, onStatusChange, disabled }) {
  if (mismatches.length === 0) {
    return <p>No mismatches found.</p>
  }
  return (
    <div className="table-scroll">
      <table>
        <thead>
          <tr>
            <th>Settlement date</th>
            <th>Trade</th>
            <th>Problem</th>
            <th>Bank</th>
            <th>Broker</th>
            <th>Likely cause</th>
            <th className="number">Money affected</th>
            <th>Status</th>
            <th>Change status</th>
          </tr>
        </thead>
        <tbody>
          {mismatches.map((mismatch) => (
            <tr key={mismatch.id}>
              <td>
                {mismatch.settlementDate}
                <small>{describeDays(mismatch.daysToSettlement)}</small>
              </td>
              <td>{mismatch.tradeRef}</td>
              <td>{describeProblem(mismatch)}</td>
              <td>
                <HighlightedValue value={mismatch.bankValue} other={mismatch.brokerValue} />
              </td>
              <td>
                <HighlightedValue value={mismatch.brokerValue} other={mismatch.bankValue} />
              </td>
              <td>{mismatch.cause}</td>
              <td className="number">{euros.format(mismatch.moneyAffected)}</td>
              <td>{STATUS_LABELS[mismatch.status]}</td>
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
