import express from "express";
import cors from "cors";
import rateLimit from "express-rate-limit";
import dotenv from "dotenv";

dotenv.config();

const app = express();
const PORT = process.env.PORT || 8080;
const GEMINI_API_KEY = process.env.GEMINI_API_KEY || "";
const PLANNING_MODEL = process.env.PLANNING_MODEL || "gemini-4-hydrogen";
const EDITING_MODEL = process.env.EDITING_MODEL || "gemini-nano-banana-2.1";
const BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models";

app.use(cors({ origin: process.env.ALLOWED_ORIGINS || "*" }));
app.use(express.json({ limit: "15mb" }));

const limiter = rateLimit({
  windowMs: 60 * 1000,
  max: 25,
  standardHeaders: true,
  legacyHeaders: false,
  message: { error: "Rate limit exceeded. Please retry in a minute." }
});
app.use("/api/", limiter);

function ensureApiKey(res) {
  if (!GEMINI_API_KEY) {
    res.status(503).json({
      error: "Server GEMINI_API_KEY is not configured. Set it in backend/.env."
    });
    return false;
  }
  return true;
}

app.get("/api/v1/health", (_req, res) => {
  res.json({
    status: "ok",
    planningModel: PLANNING_MODEL,
    editingModel: EDITING_MODEL
  });
});

/**
 * Step 1: Gemini 4 Hydrogen interprets natural-language edit instructions + image context.
 */
app.post("/api/v1/plan-edit", async (req, res) => {
  if (!ensureApiKey(res)) return;
  try {
    const { prompt, imageBase64, mimeType = "image/jpeg", conversationHistory = [] } = req.body;
    if (!prompt || !imageBase64) {
      return res.status(400).json({ error: "Both prompt and imageBase64 are required." });
    }

    const systemPrompt = `You are PixelAI, an expert photo editing director.
Analyze the user's request and image, then return ONLY valid JSON:
{
  "assistantReply": "Concise explanation of the edit plan",
  "operation": "PROMPT_EDIT | BG_REMOVE | BG_REPLACE | OBJECT_REMOVE | AUTO_ENHANCE | UPSCALE | RESTORE | COLORIZE | OUTPAINT | GEN_FILL | LIGHTING | STYLE_TRANSFER | AUTO_RETOUCH",
  "refinedPrompt": "Detailed, precise instruction for the image editing model preserving subject identity",
  "suggestedFilter": "ORIGINAL | CINEMATIC | MOODY | GOLDEN_HOUR | NOIR | CYBERPUNK | VINTAGE | ARCTIC | PORTRAIT | EMERALD"
}
Recent conversation: ${conversationHistory.join(" | ")}`;

    const upstream = await fetch(`${BASE_URL}/${PLANNING_MODEL}:generateContent`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-goog-api-key": GEMINI_API_KEY
      },
      body: JSON.stringify({
        contents: [
          {
            parts: [
              { text: `${systemPrompt}\n\nUser command: ${prompt}` },
              { inline_data: { mime_type: mimeType, data: imageBase64 } }
            ]
          }
        ],
        generationConfig: {
          temperature: 0.3,
          response_mime_type: "application/json"
        }
      })
    });

    const data = await upstream.json();
    if (!upstream.ok) {
      return res.status(upstream.status).json({ error: data?.error?.message || "Planning failed." });
    }

    const parts = data?.candidates?.[0]?.content?.parts || [];
    const text = parts.filter(p => !p.thought && p.text).map(p => p.text).join("").trim();
    const cleaned = text.replace(/^```json?\s*/i, "").replace(/```$/, "").trim();
    const parsed = JSON.parse(cleaned);
    res.json(parsed);
  } catch (err) {
    console.error("plan-edit error:", err);
    res.status(500).json({ error: "Failed to plan edit request." });
  }
});

/**
 * Step 2: Gemini Nano Banana 2.1 performs actual generative image editing.
 */
app.post("/api/v1/edit-image", async (req, res) => {
  if (!ensureApiKey(res)) return;
  try {
    const { prompt, operation = "PROMPT_EDIT", imageBase64, mimeType = "image/jpeg" } = req.body;
    if (!prompt || !imageBase64) {
      return res.status(400).json({ error: "Both prompt and imageBase64 are required." });
    }

    const parts = [
      { inline_data: { mime_type: mimeType, data: imageBase64 } },
      { text: `Edit operation: ${operation}. ${prompt} Preserve unedited areas and keep subject natural.` }
    ];

    const upstream = await fetch(`${BASE_URL}/${EDITING_MODEL}:generateContent`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-goog-api-key": GEMINI_API_KEY
      },
      body: JSON.stringify({
        contents: [{ parts }],
        generationConfig: {
          responseModalities: ["IMAGE", "TEXT"]
        }
      })
    });

    const data = await upstream.json();
    if (!upstream.ok) {
      return res.status(upstream.status).json({ error: data?.error?.message || "Image editing failed." });
    }

    const outParts = data?.candidates?.[0]?.content?.parts || [];
    const imagePart = outParts.find(p => p.inline_data?.data || p.inlineData?.data);
    const textPart = outParts.find(p => !p.thought && p.text);

    const inline = imagePart?.inline_data || imagePart?.inlineData;
    if (!inline?.data) {
      return res.status(502).json({
        error: textPart?.text || "Editing model did not return an image. Refine your prompt and retry."
      });
    }

    res.json({
      editedImageBase64: inline.data,
      mimeType: inline.mime_type || inline.mimeType || "image/png",
      assistantNote: textPart?.text || "Edit complete.",
      modelUsed: EDITING_MODEL
    });
  } catch (err) {
    console.error("edit-image error:", err);
    res.status(500).json({ error: "Generative image editing failed." });
  }
});

app.listen(PORT, () => {
  console.log(`PixelAI backend listening on :${PORT} (plan=${PLANNING_MODEL}, edit=${EDITING_MODEL})`);
});
