import { useState } from 'react'

/** A file picker. The real input covers the box, so clicking and dropping a file both work. */
export default function FileField({ label, name }) {
  const [fileName, setFileName] = useState(null)

  return (
    <label className={fileName ? 'file chosen' : 'file'}>
      <b>{label}</b>
      <span>{fileName ?? 'Choose or drop a CSV file'}</span>
      <input
        type="file"
        name={name}
        accept=".csv"
        required
        onChange={(event) => setFileName(event.target.files[0]?.name ?? null)}
      />
    </label>
  )
}
