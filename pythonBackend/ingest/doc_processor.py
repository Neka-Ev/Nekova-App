import os
from typing import List
from langchain_core.documents import Document
from langchain_community.document_loaders import TextLoader
from langchain_text_splitters import MarkdownTextSplitter

class DocProcessor:
    def __init__(self):
        self.md_splitter = MarkdownTextSplitter(
            chunk_size=800, 
            chunk_overlap=100
        )


    def process_website_manual(self, file_path: str) -> List[Document]:
        """
        专门用于读取和处理《网站AI操作手册》(website_manual.md)。
        相当于给 AI 注入了网站结构的“先验知识”。
        """
        if not os.path.exists(file_path):
            raise FileNotFoundError(f"找不到操作手册文件: {file_path}")
        # 1. 读取 Markdown 文件内容
        loader = TextLoader(file_path, encoding='utf-8')
        docs = loader.load()
        # 2. 按照 Markdown 结构切分文本
        chunks = self.md_splitter.split_documents(docs)
        # 3. 注入关键的 Metadata (重要！)
        # 这样 main.py 启动时，就能通过 source="website_manual" 找到旧数据并删除更新，防止重复
        for chunk in chunks:
            chunk.metadata["source"] = "website_manual"
            chunk.metadata["type"] = "system_instruction"
        print(f"成功解析操作手册，切分为 {len(chunks)} 个指令片段。")
        return chunks