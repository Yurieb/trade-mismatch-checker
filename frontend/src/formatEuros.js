const euros = new Intl.NumberFormat('en-IE', { style: 'currency', currency: 'EUR' })

/** Takes the amount as text, so large amounts keep every digit. */
export function formatEuros(amount) {
  return euros.format(amount)
}
