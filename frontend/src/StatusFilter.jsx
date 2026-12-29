import { STATUS_LABELS } from './statuses.js'

export default function StatusFilter({ value, onChange, disabled }) {
  return (
    <label className="filter">
      Show
      <select value={value} disabled={disabled} onChange={(event) => onChange(event.target.value)}>
        <option value="">All</option>
        {Object.entries(STATUS_LABELS).map(([status, label]) => (
          <option key={status} value={status}>{label}</option>
        ))}
      </select>
    </label>
  )
}
