import express from "express";
import dotenv from "dotenv";

dotenv.config();

const app = express();
app.use(express.json({ limit: "1mb" }));

const API_KEY = process.env.GEMINI_API_KEY;
const MODEL = process.env.GEMINI_MODEL || "gemini-4-hydrogen";

app.get("/health", (_req, res) => {
  res.json({ ok: true, service: "AI Video Studio Gemini backend" });
});

app.post("/generate", async (req, res) => {
  try {
    if (!API_KEY) {
      return res.status(500).json({ error: "GEMINI_API_KEY is not configured on the server." });
    }
    const prompt = String(req.body?.prompt || "").trim();
    if (!prompt) return res.status(400).json({ error: "prompt is required" });

    const upstream = await fetch("https://generativelanguage.googleapis.com/v1beta/interactions", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-goog-api-key": API_KEY
      },
      body: JSON.stringify({
        model: MODEL,
        input: prompt
      })
    });

    const raw = await upstream.text();
    let data;
    try { data = JSON.parse(raw); } catch { data = { raw }; }

    if (!upstream.ok) {
      return res.status(upstream.status).json({
        error: "Gemini API request failed",
        details: data
      });
    }

    // Interactions responses may contain output items; collect text parts safely.
    const textParts = [];
    const walk = (value) => {
      if (!value) return;
      if (Array.isArray(value)) {
        for (const item of value) walk(item);
      } else if (typeof value === "object") {
        if (typeof value.text === "string") textParts.push(value.text);
        for (const [key, child] of Object.entries(value)) {
          if (key !== "text") walk(child);
        }
      }
    };
    walk(data.outputs || data.output || data);
    const outputText = textParts.join("\n").trim();

    if (!outputText) {
      return res.status(502).json({
        error: "No text output found in Gemini response",
        response: data
      });
    }
    res.json({ text: outputText });
  } catch (error) {
    res.status(500).json({ error: error.message || "Unexpected backend error" });
  }
});

const port = Number(process.env.PORT || 3000);
app.listen(port, "0.0.0.0", () => {
  console.log(`AI Video Studio backend listening on port ${port}`);
});
