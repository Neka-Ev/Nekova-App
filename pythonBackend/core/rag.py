
import os
import shutil
from langchain_chroma import Chroma
from langchain_classic.chains import create_retrieval_chain
from langchain_classic.chains.combine_documents import create_stuff_documents_chain
from langchain_core.prompts import ChatPromptTemplate
from langchain_core.messages import HumanMessage, AIMessage, SystemMessage

from core.embedding import get_embeddings
from core.llm import get_llm
from config import CHROMA_DB_DIR, COLLECTION_NAME

class RAGManager:
    def __init__(self):
        self.embedding_function = get_embeddings()
        self.vector_store = Chroma(
            persist_directory=CHROMA_DB_DIR,
            embedding_function=self.embedding_function,
            collection_name=COLLECTION_NAME
        )
        self.llm = get_llm()
        self.retriever = self.vector_store.as_retriever(search_kwargs={"k": 2})

    def add_documents(self, documents):
        if not documents:
            return
        self.vector_store.add_documents(documents)
        # Chroma 0.4+ persists automatically or via specific calls depending on version
        # With newer langchain-chroma, it usually handles persistence.

    def clear_database(self):
        self.vector_store.delete_collection()
        # Re-initialize
        self.vector_store = Chroma(
            persist_directory=CHROMA_DB_DIR,
            embedding_function=self.embedding_function,
            collection_name=COLLECTION_NAME
        )

    def query(self, query: str, history: list, system_prompt: str) -> str:
        # 1. Retrieve relevant docs
        docs = self.retriever.invoke(query)
        context_text = "\n\n".join([d.page_content for d in docs])

        # 2. Construct Messages
        # System Prompt + Context
        full_system_prompt = f"""{system_prompt}

【参考知识库】(如果不相关请忽略，尽可能严格按照知识库内容回答):
{context_text}
"""
        messages = [SystemMessage(content=full_system_prompt)]

        # History
        for item in history:
            if item.role == "human":
                messages.append(HumanMessage(content=item.content))
            elif item.role == "ai":
                messages.append(AIMessage(content=item.content))

        # Current Query
        messages.append(HumanMessage(content=query))

        # 3. Invoke LLM
        response = self.llm.invoke(messages)
        return response.content

rag_manager = RAGManager()

