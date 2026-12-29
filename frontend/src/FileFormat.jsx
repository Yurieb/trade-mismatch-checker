const COLUMNS = [
  ['trade_ref', 'T00001'],
  ['trade_date', '2026-11-04'],
  ['settlement_date', '2026-11-06'],
  ['symbol', 'SAP'],
  ['side', 'BUY or SELL'],
  ['quantity', '1640'],
  ['price', '425.95'],
  ['currency', 'EUR'],
  ['counterparty', 'Kestrel Markets'],
]

export default function FileFormat() {
  return (
    <details>
      <summary>What should the files look like?</summary>
      <p>Both files need these columns, in this order, with the names on the first line.</p>
      <dl>
        {COLUMNS.map(([name, example]) => (
          <div key={name}>
            <dt>{name}</dt>
            <dd>{example}</dd>
          </div>
        ))}
      </dl>
      <p>
        You can download the{' '}
        <a href="https://github.com/Yurieb/trade-mismatch-checker/tree/main/sample-data">
          sample files on GitHub
        </a>{' '}
        and use them as a template.
      </p>
    </details>
  )
}
