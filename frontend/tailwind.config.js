/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        ink: '#12221e',
        forest: '#146c50',
        mint: '#dff4e9',
      },
    },
  },
  plugins: [],
};
