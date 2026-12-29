const NO_ANSWER = 'The server is not responding. Check that the backend is running.'

async function request(path, options) {
  let response
  try {
    response = await fetch(path, options)
  } catch {
    throw new Error(NO_ANSWER)
  }
  // The body is not JSON if the proxy could not reach the backend
  const body = await response.json().catch(() => null)
  if (!response.ok || body === null) {
    throw new Error(body?.detail ?? NO_ANSWER)
  }
  return body
}

export function getConfig() {
  return request('/api/config')
}

export function createRun(formData) {
  return request('/api/runs', { method: 'POST', body: formData })
}

export function createSampleRun() {
  return request('/api/runs/sample', { method: 'POST' })
}

export function getMismatches(runId, status) {
  const query = status ? `?status=${status}` : ''
  return request(`/api/runs/${runId}/mismatches${query}`)
}

export function getSummary(runId) {
  return request(`/api/runs/${runId}/summary`)
}

export function getTrades(mismatchId) {
  return request(`/api/mismatches/${mismatchId}/trades`)
}

/** changes can have a status, a note or both. */
export function updateMismatch(id, changes) {
  return request(`/api/mismatches/${id}`, {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(changes),
  })
}
