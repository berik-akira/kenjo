/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        // Тёмная база: в зале свет приглушён, светлая тема слепит администратора.
        ink: {
          900: '#0b0d12',
          800: '#11141c',
          700: '#171b26',
          600: '#1f2432',
          500: '#2b3242',
          400: '#3d4557',
        },
        accent: {
          DEFAULT: '#7c5cff',
          soft: '#9b85ff',
        },
      },
      fontFamily: {
        sans: ['Inter', 'Segoe UI', 'system-ui', 'sans-serif'],
        mono: ['JetBrains Mono', 'Consolas', 'monospace'],
      },
    },
  },
  plugins: [],
}
