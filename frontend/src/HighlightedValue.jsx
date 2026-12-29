import { splitDifference } from './splitDifference.js'

/** Shows value with the part that differs from other marked. */
export default function HighlightedValue({ value, other }) {
  // Missing and duplicate trades have no values to compare
  if (value === null || other === null) {
    return '-'
  }
  const [start, different, end] = splitDifference(value, other)
  return (
    <>
      {start}
      {different && <mark>{different}</mark>}
      {end}
    </>
  )
}
