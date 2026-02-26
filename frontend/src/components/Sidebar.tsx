import { Box, Divider, List, ListItemButton, ListItemText, Typography } from "@mui/material";

const quickActions = [
  "Last price for an item",
  "Invoice payment status",
  "Unpaid invoices above an amount",
  "Supplier contact details",
  "Salary summary for a period"
];

function Sidebar() {
  return (
    <Box sx={{ p: 2 }}>
      <Typography variant="h6" gutterBottom>
        Quick actions
      </Typography>
      <Typography variant="body2" color="text.secondary" gutterBottom>
        Use these as inspiration for what you can ask ConstructIQ.
      </Typography>
      <Divider sx={{ my: 1 }} />
      <List dense>
        {quickActions.map((text) => (
          <ListItemButton key={text} disabled>
            <ListItemText primary={text} />
          </ListItemButton>
        ))}
      </List>
    </Box>
  );
}

export default Sidebar;

