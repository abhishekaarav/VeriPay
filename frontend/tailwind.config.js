export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: { brand: 'var(--brand)', ink: 'var(--ink)', muted: 'var(--muted)', line: 'var(--line)', surface: 'var(--surface)', soft: 'var(--soft)' },
      fontFamily: { sans: ['Inter Variable', 'system-ui', 'sans-serif'], display: ['Plus Jakarta Sans Variable', 'Inter Variable', 'sans-serif'] },
    },
  },
}
