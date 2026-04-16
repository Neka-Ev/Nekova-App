
import os

# Zhipu AI Configuration
ZHIPU_API_KEY = "sk-889188c43c35411bba448af613260d1e"
ZHIPU_BASE_URL = "https://api.deepseek.com/v1"
ZHIPU_MODEL = "deepseek-chat"

# Vector Store Configuration
CHROMA_DB_DIR = os.path.join(os.path.dirname(os.path.dirname(__file__)),"pythonBackend","data", "chromadb")
COLLECTION_NAME = "it_web_knowledge_base"

