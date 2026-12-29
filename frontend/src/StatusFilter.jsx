import { STATUS_LABELS } from './statuses.js'

const OPTIONS = [['', 'All'], ...Object.entries(STATUS_LABELS)]

export default function StatusFilter({ value, onChange, disabled }) {
  return (
    <div className="filter" role="group" aria-label="Filter by status">
      {OPTIONS.map(([status, label]) => (
        <button
          key={status}
          type="button"
          aria-pressed={status === value}
          disabled={disabled}
          onClick={() => onChange(status)}
        >
          {label}
        </button>
      ))}
    </div>
  )
}
