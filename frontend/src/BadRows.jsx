const FILES = { BANK: 'Bank file', BROKER: 'Broker file' }

/** Rows that could not be read, so they were left out of the comparison. */
export default function BadRows({ badRows }) {
  if (badRows.length === 0) {
    return null
  }
  return (
    <section className="card">
      <h2>Rows not compared ({badRows.length})</h2>
      <ul>
        {badRows.map((row) => (
          <li key={`${row.source}-${row.lineNumber}`}>
            {FILES[row.source]}, line {row.lineNumber}
            {row.tradeRef && ` (${row.tradeRef})`}: {row.reason}
          </li>
        ))}
      </ul>
    </section>
  )
}
