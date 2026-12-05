/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    extend: {
      colors: {
        npv_purple: "#720b73",
        npv_black: "#20202b",
        npv_grey: "#777584"
      },
      fontFamily: {
        poppins: ["DM Sans", "sans-serif"],
        montserrat: ["DM Sans", "sans-serif"],
        inter: ["DM Sans", "sans-serif"],
        lato: ["DM Sans", "sans-serif"],
        cinzel: ["Cinzel", "serif"]
      }
    }
  },
  plugins: []
};
