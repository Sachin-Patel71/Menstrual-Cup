import cors from "cors";
import express from "express";
import fs from "node:fs";
import path from "node:path";
import composeRoutes from "./routes/compose.routes.js";
import jobsRoutes from "./routes/jobs.routes.js";

const app = express();
const port = Number(process.env.PORT ?? 5001);

const mediaRoot = path.resolve("storage");
fs.mkdirSync(mediaRoot, { recursive: true });

app.use(cors());
app.use(express.json());
app.use("/media", express.static(mediaRoot));

app.get("/health", (_req, res) => {
  res.json({ ok: true, service: "compose-backend" });
});

app.use("/api", composeRoutes);
app.use("/api", jobsRoutes);

app.listen(port, () => {
  console.log(`Compose backend running on http://localhost:${port}`);
});

