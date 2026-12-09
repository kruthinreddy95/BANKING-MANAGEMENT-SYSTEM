/**
 * SOUND Banking — Centralized Design Tokens (TypeScript)
 * Single Source of Truth for Web & Mobile
 */

export const tokens = {
  colors: {
    bg: '#F7F7F5',
    bgAlt: '#FFFFFF',
    surface: '#FFFFFF',
    surfaceSub: '#F4F4F2',
    border: '#E8E8E4',
    borderLight: '#F0F0EE',
    borderFocus: '#111110',
    overlay: 'rgba(0,0,0,0.48)',

    textPrimary: '#111110',
    textSecondary: '#6B6B6B',
    textMuted: '#9B9B9B',
    textInverse: '#FFFFFF',

    brand: '#111110',
    brandLight: '#F0F0EE',

    accent: '#1D6EF5',
    accentHover: '#1559CC',
    accentSubtle: '#EEF3FE',

    success: '#1B7F4B',
    successBg: '#EDFAF3',
    successBorder: '#B3E6CC',

    warning: '#92600A',
    warningBg: '#FEF7EC',
    warningBorder: '#F8D99A',

    error: '#C0392B',
    errorBg: '#FEF0EE',
    errorBorder: '#F5C2BB',

    info: '#1559CC',
    infoBg: '#EEF3FE',
  },

  fonts: {
    regular: 'Inter, system-ui, -apple-system, sans-serif',
    mono: "'IBM Plex Mono', 'SF Mono', Menlo, Consolas, monospace",
  },

  fontSize: {
    xs: 11,
    sm: 12,
    base: 14,
    md: 15,
    lg: 17,
    xl: 20,
    xxl: 24,
    display: 34,
  },

  spacing: {
    1: 4,
    2: 8,
    3: 12,
    4: 16,
    5: 20,
    6: 24,
    7: 28,
    8: 32,
    10: 40,
    12: 48,
  },

  radii: {
    sm: 4,
    md: 8,
    lg: 12,
    xl: 16,
    full: 9999,
  },

  terminology: {
    appName: 'SOUND',
    subBrand: 'Personal Banking',
    availableBalance: 'AVAILABLE BALANCE',
    transferMoney: 'Transfer Money',
    recentTransactions: 'Recent Transactions',
    moneyIn: 'Money In',
    moneyOut: 'Money Out',
    identityVerified: 'IDENTITY VERIFIED',
    kycStatus: 'KYC Verified',
  }
} as const;

export type ThemeTokens = typeof tokens;
export default tokens;
