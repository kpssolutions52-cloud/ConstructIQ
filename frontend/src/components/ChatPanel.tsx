import { Box, Button, Stack, TextField, Typography } from "@mui/material";
import { useState } from "react";

type MessageRole = "user" | "assistant";

interface Message {
  id: string;
  role: MessageRole;
  content: string;
}

function ChatPanel() {
  const [messages, setMessages] = useState<Message[]>([
    {
      id: "welcome",
      role: "assistant",
      content:
        "Hi, I am ConstructIQ. Ask me about supplier invoices, last prices, unpaid invoices, or salary summaries. I will always try to show sources for my answers."
    }
  ]);
  const [input, setInput] = useState("");
  const [isSending, setIsSending] = useState(false);

  const handleSend = async () => {
    const trimmed = input.trim();
    if (!trimmed || isSending) {
      return;
    }
    const userMessage: Message = {
      id: `user-${Date.now()}`,
      role: "user",
      content: trimmed
    };
    setMessages((prev) => [...prev, userMessage]);
    setInput("");
    setIsSending(true);

    try {
      // Placeholder: backend integration will call /api/v1/chat/query.
      const simulatedReply: Message = {
        id: `assistant-${Date.now()}`,
        role: "assistant",
        content:
          "This is a placeholder response. The backend chat API is not wired yet. Once it is available, I will answer using your finance and document data with citations."
      };
      setMessages((prev) => [...prev, simulatedReply]);
    } finally {
      setIsSending(false);
    }
  };

  const handleKeyDown: React.KeyboardEventHandler<HTMLDivElement> = (event) => {
    if (event.key === "Enter" && !event.shiftKey) {
      event.preventDefault();
      void handleSend();
    }
  };

  return (
    <Stack sx={{ height: "100%" }}>
      <Box sx={{ flex: 1, overflowY: "auto", mb: 2, pr: 1 }}>
        {messages.map((m) => (
          <Box
            key={m.id}
            sx={{
              mb: 1.5,
              display: "flex",
              justifyContent: m.role === "user" ? "flex-end" : "flex-start"
            }}
          >
            <Box
              sx={{
                maxWidth: "80%",
                px: 1.5,
                py: 1,
                borderRadius: 1.5,
                bgcolor: m.role === "user" ? "primary.main" : "grey.100",
                color: m.role === "user" ? "primary.contrastText" : "text.primary"
              }}
            >
              <Typography variant="body2" whiteSpace="pre-wrap">
                {m.content}
              </Typography>
            </Box>
          </Box>
        ))}
      </Box>
      <Box component="form" onSubmit={(e) => e.preventDefault()}>
        <Stack direction="row" spacing={1}>
          <TextField
            fullWidth
            size="small"
            multiline
            maxRows={4}
            placeholder="Ask a question about invoices, prices, suppliers, or payroll..."
            value={input}
            onChange={(e) => setInput(e.target.value)}
            onKeyDown={handleKeyDown}
          />
          <Button variant="contained" onClick={() => void handleSend()} disabled={isSending}>
            Send
          </Button>
        </Stack>
      </Box>
    </Stack>
  );
}

export default ChatPanel;

