import { useEffect, useRef } from 'react'

/**
 * Disabling a button takes the keyboard focus away from it. This puts the focus back in the
 * same group of buttons once they are enabled again. Call the second value on each click.
 */
export function useKeepFocus(disabled) {
  const group = useRef(null)
  const clicked = useRef(false)

  useEffect(() => {
    if (!disabled && clicked.current) {
      clicked.current = false
      const pressed = group.current.querySelector('[aria-pressed="true"]')
      const button = pressed ?? group.current.querySelector('button')
      button.focus()
    }
  }, [disabled])

  function markClicked() {
    clicked.current = true
  }

  return [group, markClicked]
}
