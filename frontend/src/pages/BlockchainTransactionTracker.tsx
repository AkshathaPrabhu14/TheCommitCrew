import React from "react";
import { Paper, Stack, Table, TableBody, TableCell, TableHead, TableRow, Typography } from "@mui/material";

const DEMO_TXS = [
  { application_id: "APP-123", amount: 25000, ts: "2026-03-13T10:00:00Z", hash: "0xabc123..." },
  { application_id: "APP-456", amount: 50000, ts: "2026-03-13T10:10:00Z", hash: "0xdef456..." },
  { application_id: "APP-789", amount: 12000, ts: "2026-03-13T10:20:00Z", hash: "0x987fed..." },
];

export const BlockchainTransactionTracker: React.FC = () => {
  return (
    <Stack spacing={2}>
      <Typography variant="h4" sx={{ fontWeight: 800 }}>
        Blockchain Transaction Tracker
      </Typography>
      <Typography variant="body2" sx={{ color: "rgba(203, 213, 245, 0.85)" }}>
        Track welfare transactions with verifiable blockchain hashes (demo table).
      </Typography>

      <Paper sx={{ p: 2.5 }}>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Application ID</TableCell>
              <TableCell>Amount</TableCell>
              <TableCell>Timestamp</TableCell>
              <TableCell>Blockchain Hash</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {DEMO_TXS.map((t) => (
              <TableRow key={`${t.application_id}-${t.hash}`}>
                <TableCell>{t.application_id}</TableCell>
                <TableCell>₹{t.amount.toLocaleString()}</TableCell>
                <TableCell>{new Date(t.ts).toLocaleString()}</TableCell>
                <TableCell style={{ fontFamily: "monospace" }}>{t.hash}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </Paper>
    </Stack>
  );
};

