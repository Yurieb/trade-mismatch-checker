import { STATUS_LABELS } from './statuses.js'
import { useKeepFocus } from './useKeepFocus.js'

const OPTIONS = [['', 'All'], ...Object.entries(STATUS_LABELS)]

export default function StatusFilter({ value, onChange, disabled }) {
  const [group, markClicked] = useKeepFocus(disabled)

  return (
    <div ref={group} className="filter" role="group" aria-label="Filter by status">
      {OPTIONS.map(([status, label]) => (
        <button
          key={status}
          type="button"
          aria-pressed={status === value}
          disabled={disabled}
          onClick={() => {
            markClicked()
            onChange(status)
          }}
        >
          {label}
        </button>
      ))}
    </div>
  )
}
