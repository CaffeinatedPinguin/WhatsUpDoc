import { defaultVariantColorsResolver, rem, type VariantColorsResolver } from '@mantine/core'
import type { SemanticMap } from './types'

/** A state colour is drawn from its tokens; badges and alerts use it in the light variant only. */
export function createVariantColorResolver(semantic: SemanticMap): VariantColorsResolver {
  return (input) => {
    const prefix = input.color === undefined ? undefined : semantic[input.color]
    if (prefix === undefined) {
      return defaultVariantColorsResolver(input)
    }
    return {
      background: `var(${prefix}-bg)`,
      hover: `var(${prefix}-bg)`,
      color: `var(${prefix}-text)`,
      border: `${rem(1)} solid transparent`,
    }
  }
}
