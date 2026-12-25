/**
 * Mantine theme built from tokens.
 *
 *   const {theme, cssVariablesResolver} = createAppTheme({extensions: [uptimeExtension]});
 *   <MantineProvider theme={theme} cssVariablesResolver={cssVariablesResolver}>
 */
import type { CSSVariablesResolver, MantineThemeOverride } from '@mantine/core'
import { createBridge } from './bridge'
import { createCssVariablesResolver } from './cssVariables'
import { buildMantineTheme } from './theme'
import { createVariantColorResolver } from './variant'
import type { BrandInput } from '../tokens/brand'
import { composeTokens } from '../tokens/compose'
import type { ThemeExtension } from '../tokens/extension'

export interface AppThemeOptions {
  readonly brand?: BrandInput
  readonly extensions?: readonly ThemeExtension[]
}

export interface AppTheme {
  readonly theme: MantineThemeOverride
  readonly cssVariablesResolver: CSSVariablesResolver
}

export function createAppTheme(options: AppThemeOptions = {}): AppTheme {
  const { brand, extensions = [] } = options
  const composeOptions = brand === undefined ? { extensions } : { brand, extensions }
  const tokens = composeTokens(composeOptions)
  const semantic = tokens.semanticColors
  const variantColorResolver = createVariantColorResolver(semantic)
  const bridge = createBridge()
  const theme = buildMantineTheme({ tokens, semantic, variantColorResolver })
  const cssVariablesResolver = createCssVariablesResolver(tokens, bridge)
  return { theme, cssVariablesResolver }
}
