import re
from pathlib import Path

import joblib
from fastapi import FastAPI
from pydantic import BaseModel

model = joblib.load(Path(__file__).parent / "personal_assistant_model.pkl")

# The current model was not trained on words like "hii" or "hello", so messages
# that are only a greeting are handled here. Remove this once the model is retrained.
GREETING_ONLY = re.compile(r"(hi+|hello+|hey+|namaste)( there)?\W*", re.IGNORECASE)

app = FastAPI(title="AI Personal Assistant API")


class MessageRequest(BaseModel):
    message: str


@app.post("/predict")
def predict(request: MessageRequest):
    if GREETING_ONLY.fullmatch(request.message.strip()):
        intent = "GREETING"
    else:
        intent = model.predict([request.message])[0]
    return {"message": request.message, "intent": str(intent)}
