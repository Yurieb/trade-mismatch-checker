import { formatEuros } from './formatEuros.js'

function Tile({ label, value, note, children }) {
  return (
    <div className="tile">
      <h2>{label}</h2>
      <strong>{value}</strong>
      <small>{note}</small>
      {children}
    </div>
  )
}

export default function Summary({ summary }) {
  return (
    <section className="card tiles" aria-label="Summary">
      <Tile label="Mismatches" value={summary.mismatches} note="found in this run" />
      <Tile label="Urgent" value={summary.urgent} note="overdue, or settling by tomorrow" />
      <Tile label="Money affected" value={formatEuros(summary.moneyAffected)} note="value of what is not fixed yet" />
      <Tile label="Fixed" value={summary.fixed} note={`of ${summary.mismatches} mismatches`}>
        {summary.mismatches > 0 && (
          <progress aria-label="Fixed" value={summary.fixed} max={summary.mismatches} />
        )}
      </Tile>
    </section>
  )
}
