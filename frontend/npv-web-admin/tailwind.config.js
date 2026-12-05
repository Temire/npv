/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    extend: {
      colors: {
        npv_purple: "#174d3c",
        npv_black: "#172923",
        npv_grey: "#78857d"
      },
      fontFamily: {
        poppins: ["DM Sans", "sans-serif"],
        montserrat: ["DM Sans", "sans-serif"],
        inter: ["DM Sans", "sans-serif"],
        lato: ["DM Sans", "sans-serif"]
      }
    }
  },
  plugins: []
};
