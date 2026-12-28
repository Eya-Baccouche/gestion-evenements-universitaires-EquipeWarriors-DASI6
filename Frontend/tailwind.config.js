/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{js,jsx,ts,tsx}'],
  theme: {
    extend: {
      fontFamily: {
        display: ['"Plus Jakarta Sans"', 'system-ui', 'sans-serif'],
        sans: ['Inter', 'system-ui', 'sans-serif'],
      },
      colors: {
        crimson: {
          50: '#fff1f3',
          100: '#ffe0e5',
          200: '#ffc5cf',
          300: '#ff9cad',
          400: '#fb647f',
          500: '#e93356',
          600: '#c8102e',
          700: '#a70b25',
          800: '#8b0c22',
          900: '#770f23',
        },
        campus: {
          ink: '#0f172a',
          slate: '#334155',
          muted: '#64748b',
          mist: '#f5f6fa',
        },
      },
      boxShadow: {
        glass: '0 8px 32px rgba(15, 23, 42, 0.06), inset 0 1px 0 rgba(255, 255, 255, 0.75)',
        'glass-hover': '0 16px 40px rgba(15, 23, 42, 0.10), inset 0 1px 0 rgba(255, 255, 255, 0.85)',
        crimson: '0 10px 26px rgba(200, 16, 46, 0.24)',
      },
    },
  },
  plugins: [],
};
