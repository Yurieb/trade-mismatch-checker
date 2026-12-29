import { useEffect, useRef, useState } from 'react'
import { getTrades } from './api.js'
import { describeProblem } from './describeProblem.js'
import NoteForm from './NoteForm.jsx'
import StatusButtons from './StatusButtons.jsx'
import { STATUS_LABELS } from './statuses.js'
import TradeRecords from './TradeRecords.jsx'

export default function TradeDetails({ mismatch, onUpdate, onClose, updating, updateError }) {
  const dialog = useRef(null)
  const [records, setRecords] = useState(null)
  const [loadError, setLoadError] = useState(null)
  const error = loadError ?? updateError

  // showModal keeps the keyboard inside the window and lets Escape close it
  useEffect(() => {
    if (!dialog.current.open) {
      dialog.current.showModal()
    }
  }, [])

  useEffect(() => {
    // Ignore the answer if the window was closed before it arrived
    let ignore = false
    getTrades(mismatch.id)
      .then((loaded) => ignore || setRecords(loaded))
      .catch((e) => ignore || setLoadError(e.message))
    return () => {
      ignore = true
    }
  }, [mismatch.id])

  return (
    <dialog ref={dialog} aria-labelledby="trade-title" onClose={onClose}>
      <div className="details-header">
        <div>
          <h2 id="trade-title">Trade {mismatch.tradeRef}</h2>
          <p>{describeProblem(mismatch)}. {mismatch.cause}.</p>
        </div>
        <button type="button" className="secondary" onClick={() => dialog.current.close()}>
          Close
        </button>
      </div>
      {error && <p className="error" role="alert">{error}</p>}
      {records && <TradeRecords bank={records.bank} broker={records.broker} />}
      {!records && !loadError && <p>Loading...</p>}
      <div className="details-status">
        <span className={`status ${mismatch.status.toLowerCase()}`}>{STATUS_LABELS[mismatch.status]}</span>
        <StatusButtons
          mismatch={mismatch}
          onChange={(id, status) => onUpdate(id, { status })}
          disabled={updating}
        />
      </div>
      <NoteForm
        note={mismatch.note}
        onSave={(note) => onUpdate(mismatch.id, { note })}
        disabled={updating}
      />
    </dialog>
  )
}
