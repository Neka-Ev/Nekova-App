# core/expert_rag.py
from typing import TypedDict, List, Any
from langchain_core.prompts import ChatPromptTemplate
from langchain_core.messages import HumanMessage, AIMessage, SystemMessage
from langchain_core.output_parsers import StrOutputParser
from langchain_community.tools.ddg_search import DuckDuckGoSearchRun
from langgraph.graph import StateGraph, END
from langchain_core.documents import Document

from core.llm import get_llm
from core.rag import rag_manager  # 复用已有的本地向量库检索器

# 1. 定义状态图流转的数据结构
class GraphState(TypedDict):
    question: str
    history: List[Any]  # 接收前端的 HistoryItem 列表
    system_prompt: str
    documents: List[Document]
    web_search_needed: bool
    generation: str

# 2. 节点逻辑
def retrieve_node(state: GraphState):
    """节点1：从 ChromaDB 本地知识库检索"""
    print("🧠 [专家模式] 步骤 1/4: 检索本地向量库...")
    question = state["question"]
    documents = rag_manager.retriever.invoke(question)
    return {"documents": documents, "question": question}

def grade_documents_node(state: GraphState):
    """节点2：Self-RAG 核心。让 LLM 评估检索到的文档是否有用"""
    print("🧠 [专家模式] 步骤 2/4: AI 正在反思本地资料有效性...")
    question = state["question"]
    documents = state["documents"]
    llm = get_llm()

    # 评分器 Prompt
    prompt = ChatPromptTemplate.from_template(
        """你是一名严格的资料审核员。请判断提供的文档是否包含能回答用户问题的直接信息。
        如果你认为有用，请输出 'yes'。如果毫无关联，请输出 'no'。绝对不要输出其他任何解释性文字。
        
        文档内容: {context}
        用户问题: {question}"""
    )
    grader_chain = prompt | llm | StrOutputParser()

    filtered_docs = []
    web_search_needed = False

    for d in documents:
        # LLM 打分
        score = grader_chain.invoke({"question": question, "context": d.page_content})
        if "yes" in score.lower():
            filtered_docs.append(d)

    if not filtered_docs:
        print("  -> 本地资料不足，触发联网搜索协议！")
        web_search_needed = True
    else:
        print(f"  -> 本地资料合格，保留 {len(filtered_docs)} 篇相关文档。")

    return {"documents": filtered_docs, "web_search_needed": web_search_needed}

def web_search_node(state: GraphState):
    """节点 3：调用 DuckDuckGo 搜索外网"""
    print("🌐 [专家模式] 步骤 3/4: 正在进行 DuckDuckGo 全网搜索...")
    question = state["question"]
    search = DuckDuckGoSearchRun()
    
    try:
        print(f"  -> 搜索关键词：{question}")
        docs_text = search.invoke(question)
        web_doc = Document(page_content=docs_text, metadata={"source": "互联网搜索引擎"})
        documents = state["documents"]
        documents.append(web_doc)
        print(f"  -> 成功获取全网实时数据！(内容长度：{len(docs_text)} 字符)")
    except Exception as e:
        print(f"  -> 联网搜索失败：{e}")
        documents = state["documents"]

    return {"documents": documents}

def generate_node(state: GraphState):
    """节点 4：融合所有信息、历史记录进行最终回答"""
    print("🧠 [专家模式] 步骤 4/4: 正在融合所有数据，进行深度逻辑生成...")
    question = state["question"]
    documents = state["documents"]
    history = state["history"]
    system_prompt = state["system_prompt"]
    llm = get_llm()

    # 分离本地文档和网络搜索结果
    local_docs = [d for d in documents if d.metadata.get('source', '') != '互联网搜索引擎']
    web_docs = [d for d in documents if d.metadata.get('source', '') == '互联网搜索引擎']
    
    # 构建本地知识库上下文
    local_context = "\n\n---\n\n".join([f"[本地知识库] {d.page_content}" for d in local_docs])
    
    # 构建网络搜索上下文 (此时 web_docs 里已经包含了 snippet, title, link)
    web_context = "\n\n---\n\n".join([f"[网络实时信息] {d.page_content}" for d in web_docs])
    
    # 构建完整的系统 Prompt
    full_system_prompt = f"""{system_prompt}

【专家模式参考资料】

📚 本地知识库信息:
{local_context if local_context else '无'}

🌐 网络实时搜索信息 (包含内容片段、网页标题和链接):
{web_context if web_context else '无'}

【回答要求】
1. 请综合以上所有信息详尽、专业地回答用户问题。
2. 如果使用了网络搜索信息，请在正文中自然提及，例如："根据最新的网络资料..."。
3. 如果本地知识库和网络信息有冲突，请优先采用网络实时信息，并说明差异。
4. 🌟【强制要求】如果本次回答利用了《网络实时搜索信息》中的资料，你**必须**在回答的最末尾（动作指令之前），附带一个参考链接列表！
   请严格从网络信息中提取 `link` 和 `title`，按照以下 Markdown 格式输出：
   
   **参考来源：**
   - [网页标题1](网页链接1)
   - [网页标题2](网页链接2)
"""
    messages = [SystemMessage(content=full_system_prompt)]

    # 注入历史记录
    for item in history:
        # 这里兼容你发过来的 HistoryItem 对象，或者普通的字典结构
        role = item.role if hasattr(item, 'role') else item.get('role', '')
        content = item.content if hasattr(item, 'content') else item.get('content', '')
        
        if role == "human":
            messages.append(HumanMessage(content=content))
        elif role == "ai":
            messages.append(AIMessage(content=content))
    # 当前问题
    messages.append(HumanMessage(content=question))
    # 调用大模型
    response = llm.invoke(messages)
    return {"generation": response.content}

# 3. 边控制 (条件路由)
def decide_to_generate(state: GraphState):
    """判断是否需要走 web_search 节点"""
    if state["web_search_needed"]:
        return "web_search"
    else:
        return "generate"

# 4. 构建图并编译
workflow = StateGraph(GraphState)

workflow.add_node("retrieve", retrieve_node)
workflow.add_node("grade_documents", grade_documents_node)
workflow.add_node("web_search", web_search_node)
workflow.add_node("generate", generate_node)

workflow.set_entry_point("retrieve")
workflow.add_edge("retrieve", "grade_documents")
workflow.add_conditional_edges(
    "grade_documents",
    decide_to_generate,
    {"web_search": "web_search", "generate": "generate"}
)
workflow.add_edge("web_search", "generate")
workflow.add_edge("generate", END)

# 对外暴露出这个强大的应用实例
expert_app = workflow.compile()