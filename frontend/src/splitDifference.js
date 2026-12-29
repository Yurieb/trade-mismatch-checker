/**
 * Splits value into [start, different, end], where start and end are the same in both values.
 * For 425.95 and 425.59 this gives ['425.', '95', ''].
 */
export function splitDifference(value, other) {
  const shortest = Math.min(value.length, other.length)
  let start = 0
  while (start < shortest && value[start] === other[start]) {
    start++
  }
  let end = 0
  // Stop before the start part, so no character is counted twice
  while (end < shortest - start && value.at(-1 - end) === other.at(-1 - end)) {
    end++
  }
  const endIndex = value.length - end
  return [value.slice(0, start), value.slice(start, endIndex), value.slice(endIndex)]
}
