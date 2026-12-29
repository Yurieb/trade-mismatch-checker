import { useState } from 'react'

export default function NoteForm({ note, onSave, disabled }) {
  const [text, setText] = useState(note ?? '')
  const changed = text.trim() !== (note ?? '')

  function handleSubmit(event) {
    event.preventDefault()
    onSave(text)
  }

  return (
    <form className="note" onSubmit={handleSubmit}>
      <label>
        <b>Note</b>
        <textarea
          rows="3"
          maxLength={500}
          placeholder="For example: emailed the broker"
          value={text}
          onChange={(event) => setText(event.target.value)}
        />
      </label>
      <button type="submit" className="secondary" disabled={disabled || !changed}>
        Save note
      </button>
      {note && !changed && <small role="status">Saved</small>}
    </form>
  )
}
