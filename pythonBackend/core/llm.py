# core/llm.py

from langchain_openai import ChatOpenAI
from config import ZHIPU_API_KEY, ZHIPU_BASE_URL, ZHIPU_MODEL

_llm_instance = None

def get_llm():
    global _llm_instance

    if _llm_instance is None:
        _llm_instance = ChatOpenAI(
            model=ZHIPU_MODEL,
            api_key=ZHIPU_API_KEY,
            base_url=ZHIPU_BASE_URL,
            temperature=0.2,
        )

    return _llm_instance