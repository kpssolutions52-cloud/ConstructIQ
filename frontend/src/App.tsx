import { Box, Container, Grid, Paper, Typography } from "@mui/material";
import ChatPanel from "./components/ChatPanel";
import Sidebar from "./components/Sidebar";

function App() {
  return (
    <Box sx={{ minHeight: "100vh", bgcolor: "#f4f6f8", py: 2 }}>
      <Container maxWidth="xl">
        <Typography variant="h4" gutterBottom fontWeight={600}>
          ConstructIQ
        </Typography>
        <Typography variant="subtitle1" color="text.secondary" gutterBottom>
          Construction finance and document intelligence copilot
        </Typography>
        <Grid container spacing={2} sx={{ mt: 1 }}>
          <Grid item xs={12} md={3}>
            <Sidebar />
          </Grid>
          <Grid item xs={12} md={9}>
            <Paper elevation={1} sx={{ p: 2, height: "75vh", display: "flex", flexDirection: "column" }}>
              <ChatPanel />
            </Paper>
          </Grid>
        </Grid>
      </Container>
    </Box>
  );
}

export default App;

