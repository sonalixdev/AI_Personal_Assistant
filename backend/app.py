
import os
from pathlib import Path

import joblib
import requests
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel

app = FastAPI(
    title="AI Personal Assistant API",
    description="AI Personal Assistant powered by Groq"
)

# Load the trained intent-classification model.
MODEL_PATH = Path(__file__).with_name("personal_assistant_model.pkl")
model = joblib.load(MODEL_PATH) if MODEL_PATH.exists() else None

# Groq configuration
GROQ_URL = "https://api.groq.com/openai/v1/chat/completions"
GROQ_MODEL = "openai/gpt-oss-20b"

conversation_history = {}


class MessageRequest(BaseModel):
    message: str


class ChatRequest(BaseModel):
    message: str
    session_id: str = "default"


@app.get("/")
def home():
    return {
        "status": "success",
        "message": "AI Personal Assistant API is running"
    }


@app.get("/health")
def health():
    return {
        "status": "healthy",
        "ai_provider": "Groq",
        "model": GROQ_MODEL
    }


@app.post("/predict")
def predict_intent(request: MessageRequest):
    if model is None:
        raise HTTPException(
            status_code=503,
            detail="Intent classification model is unavailable"
        )

    prediction = model.predict([request.message])[0]

    return {
        "message": request.message,
        "intent": str(prediction)
    }


@app.post("/chat")
def chat(request: ChatRequest):
    api_key = os.getenv("GROQ_API_KEY")

    if not api_key:
        raise HTTPException(
            status_code=503,
            detail="GROQ_API_KEY is not configured"
        )

    session_id = request.session_id

    if session_id not in conversation_history:
        conversation_history[session_id] = [
            {
                "role": "system",
                "content": (
                    "You are a friendly, helpful AI personal assistant. "
                    "Answer naturally, clearly and conversationally. "
                    "Remember the previous messages in the conversation."
                )
            }
        ]

    history = conversation_history[session_id]
    history.append({
        "role": "user",
        "content": request.message
    })

    try:
        response = requests.post(
            GROQ_URL,
            headers={
                "Authorization": f"Bearer {api_key}",
                "Content-Type": "application/json"
            },
            json={
                "model": GROQ_MODEL,
                "messages": history,
                "temperature": 0.7,
                "max_tokens": 1024
            },
            timeout=60
        )

        response.raise_for_status()

        answer = response.json()["choices"][0]["message"]["content"]

        history.append({
            "role": "assistant",
            "content": answer
        })

        # Keep the system prompt and latest 20 messages.
        if len(history) > 21:
            conversation_history[session_id] = (
                [history[0]] + history[-20:]
            )

        return {
            "status": "success",
            "message": request.message,
            "reply": answer,
            "session_id": session_id
        }

    except requests.exceptions.HTTPError as error:
        if history and history[-1]["role"] == "user":
            history.pop()

        detail = "Groq API request failed."

        if error.response is not None:
            try:
                detail = error.response.json().get(
                    "error", {}
                ).get("message", detail)
            except ValueError:
                pass

        raise HTTPException(status_code=502, detail=detail)

    except requests.exceptions.RequestException:
        if history and history[-1]["role"] == "user":
            history.pop()

        raise HTTPException(
            status_code=502,
            detail="Unable to connect to the Groq AI service."
        )

    except (KeyError, ValueError):
        if history and history[-1]["role"] == "user":
            history.pop()

        raise HTTPException(
            status_code=502,
            detail="Invalid response received from Groq."
        )
