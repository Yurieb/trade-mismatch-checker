import HighlightedValue from './HighlightedValue.jsx'
import UploadForm from './UploadForm.jsx'

function DemoNotice() {
  return (
    <section className="card">
      <h2>Want to compare your own files?</h2>
      <p>
        This is a live demo, so it only uses sample data. Nobody else can see your run, and
        old runs are deleted.
      </p>
      <p>
        To upload your own files,{' '}
        <a href="https://github.com/Yurieb/trade-mismatch-checker#running-it">run the project locally</a>.
      </p>
    </section>
  )
}

// Real rows from the sample data
const EXAMPLES = [
  { field: 'Price', bank: '425.95', broker: '425.59', cause: 'Two neighbouring digits swapped' },
  { field: 'Price', bank: '52.00', broker: '520.00', cause: 'Extra or missing zero' },
  { field: 'Trade date', bank: '2026-11-04', broker: '2026-04-11', cause: 'Day and month swapped' },
]

export default function StartPage({ demo, onUpload, onSample, loading, error }) {
  return (
    <>
      {error && <p className="error" role="alert">{error}</p>}
      <div className="start">
        <section className="intro">
          <h1>Find the trades that don't match</h1>
          <p>
            A bank and its broker each keep a record of the same trade. This compares the two, shows
            every difference with its likely cause, and puts the most urgent ones first.
          </p>
          <button type="button" disabled={loading} onClick={onSample}>
            {loading ? 'Comparing...' : 'Try it with sample data'}
          </button>
          <small>1,000 generated trades with 50 planted mistakes.</small>
        </section>
        {demo === true && <DemoNotice />}
        {demo === false && <UploadForm onUpload={onUpload} loading={loading} />}
      </div>
      <section aria-labelledby="examples">
        <h2 id="examples">What it catches</h2>
        <ul className="examples">
          {EXAMPLES.map(({ field, bank, broker, cause }) => (
            <li key={cause} className="card">
              <h3>{cause}</h3>
              <dl>
                <dt>Bank {field.toLowerCase()}</dt>
                <dd><HighlightedValue value={bank} other={broker} /></dd>
                <dt>Broker {field.toLowerCase()}</dt>
                <dd><HighlightedValue value={broker} other={bank} /></dd>
              </dl>
            </li>
          ))}
        </ul>
      </section>
    </>
  )
}
