import js from '@eslint/js'
import { defineConfig, globalIgnores } from 'eslint/config'
import { createTypeScriptImportResolver } from 'eslint-import-resolver-typescript'
import { importX } from 'eslint-plugin-import-x'
import reactHooks from 'eslint-plugin-react-hooks'
import { reactRefresh } from 'eslint-plugin-react-refresh'
import { readdirSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import globals from 'globals'
import tseslint from 'typescript-eslint'

const rootDir = dirname(fileURLToPath(import.meta.url))

const features = readdirSync(join(rootDir, 'src', 'features'), { withFileTypes: true })
  .filter((entry) => entry.isDirectory())
  .map((entry) => entry.name)

const featureBoundaryMessage =
  'Import a feature only through its public entry point features/<name>/index.ts.'

// Every feature is private to the app except its index, and closed to the other features.
const featureZones = features.flatMap((feature) => [
  {
    target: 'src/app',
    from: `src/features/${feature}`,
    except: ['./index.ts'],
    message: featureBoundaryMessage,
  },
  ...features
    .filter((other) => other !== feature)
    .map((other) => ({
      target: `src/features/${other}`,
      from: `src/features/${feature}`,
      message: featureBoundaryMessage,
    })),
])

const boundaryZones = [
  ...featureZones,
  {
    target: 'src/features',
    from: 'src/app',
    message: 'Features cannot import app modules.',
  },
  {
    target: 'src/shared',
    from: 'src/app',
    message: 'Shared modules cannot import app modules.',
  },
  {
    target: 'src/shared',
    from: 'src/features',
    message: 'Shared modules cannot import features.',
  },
]

const testFiles = ['src/**/*.test.{ts,tsx}', 'src/test/**']

const applicationFiles = ['src/app/**', 'src/features/**']

const closedSetMessage =
  'Declare a closed set of strings once as an `as const` object with a same-named type.'

const closedSetRestrictions = [
  {
    // A union used directly as a type argument (`Omit<T, 'a' | 'b'>`) is a key list.
    selector:
      'TSUnionType:not(TSTypeParameterInstantiation > TSUnionType):has(> TSLiteralType[literal.value=/^/])',
    message: closedSetMessage,
  },
  {
    selector:
      "CallExpression[callee.object.name='z'][callee.property.name='enum'] > ArrayExpression",
    message: closedSetMessage,
  },
  {
    selector: 'TSEnumDeclaration',
    message: closedSetMessage,
  },
]

const propsRestrictions = [
  {
    selector: 'TSInterfaceDeclaration[id.name=/Props$/] > TSInterfaceBody[body.length>8]',
    message: 'A component takes at most 8 props; split it or let it read its own data.',
  },
]

const tokenMessage =
  'Use theme tokens (var(--app-*)) or Mantine theme values instead of hex colours and px'

// Colours, sizes and spacing in application code come from theme tokens.
const tokenRestrictions = [
  {
    selector:
      'Literal[value=/#(?:[0-9a-fA-F]{8}|[0-9a-fA-F]{6}|[0-9a-fA-F]{3,4})(?![0-9a-fA-F])|(^|[^0-9A-Za-z_])[0-9]+([.][0-9]+)?px/]',
    message: tokenMessage,
  },
  {
    selector:
      'TemplateElement[value.raw=/#(?:[0-9a-fA-F]{8}|[0-9a-fA-F]{6}|[0-9a-fA-F]{3,4})(?![0-9a-fA-F])|(^|[^A-Za-z])px([^A-Za-z]|$)/]',
    message: tokenMessage,
  },
  {
    selector: "JSXAttribute[name.name='size'] > JSXExpressionContainer > Literal[value=/^\\d+$/]",
    message: tokenMessage,
  },
]

const commonRestrictions = [...closedSetRestrictions, ...propsRestrictions]

const deferredWorkMessage =
  'Do not defer work with timers or microtasks. Keep state in TanStack Query.'

const deferredNames = ['queueMicrotask', 'setTimeout', 'setInterval', 'requestAnimationFrame']

const deferredGlobals = deferredNames.map((name) => ({ name, message: deferredWorkMessage }))

const deferredProperties = ['window', 'globalThis'].flatMap((object) =>
  deferredNames.map((property) => ({ object, property, message: deferredWorkMessage })),
)

export default defineConfig([
  globalIgnores(['dist']),
  {
    files: ['**/*.{ts,tsx}'],
    extends: [
      js.configs.recommended,
      tseslint.configs.strictTypeChecked,
      tseslint.configs.stylisticTypeChecked,
      reactHooks.configs.flat.recommended,
    ],
    languageOptions: {
      ecmaVersion: 2023,
      globals: globals.browser,
      parserOptions: {
        projectService: true,
        tsconfigRootDir: import.meta.dirname,
      },
    },
    plugins: {
      'import-x': importX,
    },
    settings: {
      'import-x/extensions': ['.ts', '.tsx'],
      'import-x/resolver-next': [
        createTypeScriptImportResolver({
          alwaysTryTypes: true,
          project: join(rootDir, 'tsconfig.app.json'),
        }),
      ],
    },
    rules: {
      complexity: ['error', 10],
      curly: ['error', 'all'],
      eqeqeq: ['error', 'always'],
      'max-depth': ['error', 2],
      'max-lines': ['error', 300],
      'max-lines-per-function': ['error', 80],
      'max-params': ['error', 5],
      'max-statements': ['error', 25],
      'no-console': 'error',
      'no-else-return': 'error',
      'no-implicit-coercion': 'error',
      'no-nested-ternary': 'error',
      'no-param-reassign': 'error',
      'prefer-const': 'error',
      '@typescript-eslint/consistent-type-imports': 'error',
      '@typescript-eslint/explicit-module-boundary-types': 'error',
      '@typescript-eslint/switch-exhaustiveness-check': 'error',
    },
  },
  {
    files: ['src/**/*.{ts,tsx}'],
    ignores: testFiles,
    rules: {
      'import-x/no-cycle': ['error', { ignoreExternal: true }],
      'import-x/no-restricted-paths': ['error', { basePath: rootDir, zones: boundaryZones }],
      'no-restricted-globals': ['error', ...deferredGlobals],
      'no-restricted-properties': ['error', ...deferredProperties],
      'no-restricted-syntax': ['error', ...commonRestrictions],
    },
  },
  {
    // Numbers in application code get a name; theme code and tests are exempt.
    files: applicationFiles,
    ignores: testFiles,
    rules: {
      '@typescript-eslint/no-magic-numbers': [
        'error',
        { ignore: [-1, 0, 1], ignoreArrayIndexes: true, enforceConst: true },
      ],
    },
  },
  {
    // no-restricted-syntax is one rule: this block repeats the common list.
    files: [...applicationFiles, 'src/shared/ui/**'],
    ignores: testFiles,
    rules: {
      'no-restricted-syntax': ['error', ...commonRestrictions, ...tokenRestrictions],
    },
  },
  {
    // Fast Refresh only applies to component modules.
    files: ['**/*.tsx'],
    extends: [reactRefresh.configs.vite()],
  },
])
