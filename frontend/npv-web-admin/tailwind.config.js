/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    extend: {
      colors: {
        npv_purple: "#174d3c",
        npv_black: "#172923",
        npv_grey: "#5f6c64",
        // AA pairs (PAR-3): disabled 5.28:1; danger/success on their tints >= 4.9:1
        npv_disabled: "#e6ebe5",
        npv_disabled_text: "#56625a",
        npv_danger: "#9e4f3b",
        npv_success: "#2b6a46"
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
