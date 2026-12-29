import FileField from './FileField.jsx'

export default function UploadForm({ onUpload, loading }) {
  function handleSubmit(event) {
    // Stop the browser from reloading the page
    event.preventDefault()
    onUpload(new FormData(event.currentTarget))
  }

  // The input names must match the parameters in RunController
  return (
    <form className="card upload" onSubmit={handleSubmit}>
      <h2>Compare your own files</h2>
      <FileField label="Bank file" name="bankFile" />
      <FileField label="Broker file" name="brokerFile" />
      <label className="date">
        <b>As of date</b>
        <input type="date" name="asOf" required />
      </label>
      <button type="submit" disabled={loading}>
        {loading ? 'Comparing...' : 'Compare files'}
      </button>
      <small>EUR trades only, up to 10 MB per file.</small>
    </form>
  )
}
