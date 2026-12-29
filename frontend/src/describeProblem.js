const PROBLEMS = {
  MISSING_FROM_BANK: 'Missing from bank file',
  MISSING_FROM_BROKER: 'Missing from broker file',
  DUPLICATE_IN_BANK: 'Duplicate in bank file',
  DUPLICATE_IN_BROKER: 'Duplicate in broker file',
}

export function describeProblem(mismatch) {
  if (mismatch.type === 'FIELD_DIFFERENT') {
    return `Different ${mismatch.field.replace('_', ' ')}`
  }
  return PROBLEMS[mismatch.type]
}
