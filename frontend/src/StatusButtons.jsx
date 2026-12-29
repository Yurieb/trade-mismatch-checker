import { useKeepFocus } from './useKeepFocus.js'

const INVESTIGATE = { status: 'INVESTIGATING', label: 'Investigate' }
const FIX = { status: 'FIXED', label: 'Mark fixed' }
const REOPEN = { status: 'OPEN', label: 'Reopen' }

// The buttons to show for each current status
const ACTIONS = {
  OPEN: [INVESTIGATE, FIX],
  INVESTIGATING: [FIX],
  FIXED: [REOPEN],
}

export default function StatusButtons({ mismatch, onChange, disabled }) {
  const [group, markClicked] = useKeepFocus(disabled)

  return (
    <div className="actions" ref={group}>
      {ACTIONS[mismatch.status].map(({ status, label }) => (
        <button
          key={status}
          type="button"
          disabled={disabled}
          aria-label={`${label} ${mismatch.tradeRef}`}
          onClick={() => {
            markClicked()
            onChange(mismatch.id, status)
          }}
        >
          {label}
        </button>
      ))}
    </div>
  )
}
