
import os
import logging
from dotenv import load_dotenv
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field
from google import genai
from google.genai import types

load_dotenv()

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("hamsi")

app = FastAPI(title="HAMSI AI Gemini API", version="0.3.0")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=False,
    allow_methods=["GET", "POST"],
    allow_headers=["*"],
)

class Message(BaseModel):
    role: str = Field(pattern="^(user|assistant)$")
    content: str = Field(min_length=1, max_length=30000)

class ChatRequest(BaseModel):
    messages: list[Message]
    mode: str = "chat"

SYSTEM = """You are HAMSI AI, a careful expert software engineering assistant.
Help beginners clearly. When asked to create code, provide complete code and label filenames.
Prefer secure, maintainable solutions. Never claim code was executed or tested unless it actually was.
For website/app requests, include setup instructions. This server does not execute arbitrary code.
Reply in the user's language when practical."""

@app.get("/health")
def health():
    return {
        "ok": True,
        "app": "HAMSI AI",
        "provider": "Google Gemini"
    }

@app.post("/api/chat")
def chat(req: ChatRequest):
    key = os.getenv("GEMINI_API_KEY")

    if not key or key == "paste_your_new_key_here":
        raise HTTPException(
            status_code=503,
            detail="GEMINI_API_KEY set pannala. Render Environment-la add pannunga."
        )

    try:
        client = genai.Client(api_key=key)

        contents = []

        for item in req.messages[-30:]:
            contents.append(
                types.Content(
                    role="model" if item.role == "assistant" else "user",
                    parts=[types.Part(text=item.content)]
                )
            )

        model_name = os.getenv(
            "GEMINI_MODEL",
            "gemini-3.5-flash-lite"
        )

        response = client.models.generate_content(
            model=model_name,
            contents=contents,
            config=types.GenerateContentConfig(
                system_instruction=SYSTEM + f"\nCurrent HAMSI AI mode: {req.mode}.",
                max_output_tokens=6000,
                temperature=0.5,
            ),
        )

        answer = response.text or "AI response empty-a irukku. Marubadi try pannunga."

        return {"answer": answer}

    except Exception:
        logger.exception("Gemini request failed")
        raise HTTPException(
            status_code=502,
            detail="Gemini சேவையுடன் இணைக்க முடியவில்லை. API key, model பெயர், இணைய இணைப்பு மற்றும் quota-ஐ சரிபார்க்கவும்."
        )
