export default function UploadForm({ onUpload, loading }) {
  function handleSubmit(event) {
    // Stop the browser from reloading the page
    event.preventDefault()
    onUpload(new FormData(event.currentTarget))
  }

  // The input names must match the parameters in RunController
  return (
    <form className="upload" onSubmit={handleSubmit}>
      <label>
        Bank file
        <input type="file" name="bankFile" accept=".csv" required />
      </label>
      <label>
        Broker file
        <input type="file" name="brokerFile" accept=".csv" required />
      </label>
      <label>
        As of date
        <input type="date" name="asOf" required />
      </label>
      <button type="submit" disabled={loading}>
        {loading ? 'Comparing...' : 'Compare files'}
      </button>
    </form>
  )
}
