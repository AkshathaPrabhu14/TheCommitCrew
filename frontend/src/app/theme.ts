import { createTheme } from "@mui/material/styles";

export const theme = createTheme({
  palette: {
    mode: "dark",
    primary: { main: "#1d4ed8" },
    secondary: { main: "#06b6d4" },
    background: {
      default: "#070b16",
      paper: "#0e1527",
    },
  },
  shape: { borderRadius: 14 },
  typography: {
    fontFamily: 'Inter, system-ui, -apple-system, "Segoe UI", sans-serif',
  },
  components: {
    MuiPaper: {
      styleOverrides: {
        root: {
          border: "1px solid rgba(148, 163, 184, 0.22)",
        },
      },
    },
  },
});

