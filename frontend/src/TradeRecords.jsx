import HighlightedValue from './HighlightedValue.jsx'

const FIELDS = [
  ['tradeDate', 'Trade date'],
  ['settlementDate', 'Settlement date'],
  ['symbol', 'Symbol'],
  ['side', 'Side'],
  ['quantity', 'Quantity'],
  ['price', 'Price'],
  ['currency', 'Currency'],
  ['counterparty', 'Counterparty'],
]

/** 10.5 and 10.50 are the same price, so zeros at the end don't count as a difference. */
function withoutEndZeros(price) {
  return price.includes('.') ? price.replace(/\.?0+$/, '') : price
}

function Value({ field, row, other }) {
  const value = String(row[field])
  const otherValue = other ? String(other[field]) : value
  if (field === 'price' && withoutEndZeros(value) === withoutEndZeros(otherValue)) {
    return value
  }
  return <HighlightedValue value={value} other={otherValue} />
}

/** One column per record. A duplicate trade has more than one record from the same file. */
export default function TradeRecords({ bank, broker }) {
  if (bank.length === 0 && broker.length === 0) {
    return <p>The full records were not saved for this run.</p>
  }
  const columns = [
    ...bank.map((row, i) => ({ name: bank.length > 1 ? `Bank ${i + 1}` : 'Bank', row, other: broker[0] })),
    ...broker.map((row, i) => ({ name: broker.length > 1 ? `Broker ${i + 1}` : 'Broker', row, other: bank[0] })),
  ]
  return (
    <>
      <div className="table-scroll">
        <table>
          <thead>
            <tr>
              <th>Field</th>
              {columns.map(({ name }) => <th key={name}>{name}</th>)}
            </tr>
          </thead>
          <tbody>
            {FIELDS.map(([field, label]) => (
              <tr key={field}>
                <th scope="row">{label}</th>
                {columns.map(({ name, row, other }) => (
                  <td key={name}><Value field={field} row={row} other={other} /></td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {bank.length === 0 && <p>There is no bank record to compare with.</p>}
      {broker.length === 0 && <p>There is no broker record to compare with.</p>}
    </>
  )
}
