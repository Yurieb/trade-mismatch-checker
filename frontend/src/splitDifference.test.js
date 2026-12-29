import assert from 'node:assert/strict'
import { test } from 'node:test'
import { splitDifference } from './splitDifference.js'

test('marks two swapped digits', () => {
  assert.deepEqual(splitDifference('425.95', '425.59'), ['425.', '95', ''])
  assert.deepEqual(splitDifference('120.77', '210.77'), ['', '12', '0.77'])
})

test('marks an extra zero only in the value that has it', () => {
  assert.deepEqual(splitDifference('520.00', '52.00'), ['52', '0', '.00'])
  assert.deepEqual(splitDifference('52.00', '520.00'), ['52', '', '.00'])
})

test('marks the day and month when they are swapped', () => {
  assert.deepEqual(splitDifference('2026-11-04', '2026-04-11'), ['2026-', '11-04', ''])
})

test('does not count repeated digits twice', () => {
  assert.deepEqual(splitDifference('1000', '100'), ['100', '0', ''])
})

test('marks the whole value when nothing matches', () => {
  assert.deepEqual(splitDifference('BUY', 'SELL'), ['', 'BUY', ''])
})
