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

export function createRun(formData) {
  return request('/api/runs', { method: 'POST', body: formData })
}

export function getMismatches(runId) {
  return request(`/api/runs/${runId}/mismatches`)
}
