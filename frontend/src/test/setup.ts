import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach } from 'vitest'

// Sans les globales de Vitest, Testing Library ne retire pas elle-même les composants affichés
afterEach(cleanup)
