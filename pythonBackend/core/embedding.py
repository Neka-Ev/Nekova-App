from langchain_huggingface import HuggingFaceEmbeddings
import os
# If you prefer not to download models locally (large files),
# you could switch to ZhipuAI embeddings or OpenAI embeddings here.
# For this demo, we use a lightweight local model.

def get_embeddings():
    # Utilizing a lightweight, high-performance model suitable for semantic search
    # This will download the model to local cache on first run (approx 80MB)
    path = os.path.join(os.path.dirname(os.path.dirname(__file__)), "models", "local-model", "all-MiniLM-L6-v2")

    return HuggingFaceEmbeddings(model_name="all-MiniLM-L6-v2" if not os.path.exists(path) else path)

