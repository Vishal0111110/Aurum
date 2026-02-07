/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        live: {
          DEFAULT: '#10b981',
          dark: '#059669',
        },
        simulation: {
          DEFAULT: '#3b82f6',
          dark: '#2563eb',
        },
        research: {
          DEFAULT: '#8b5cf6',
          dark: '#7c3aed',
        },
        bullish: '#10b981',
        bearish: '#ef4444',
        neutral: '#6b7280',
      },
    },
  },
  plugins: [],
}
