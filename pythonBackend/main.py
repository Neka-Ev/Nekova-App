from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
import os
import re
import base64
import json
from contextlib import asynccontextmanager
from langchain_core.messages import SystemMessage, HumanMessage
from core.expert_rag import expert_app

from models.api_models import (
    ChatRequest,
    ChatResponse,
    KnowledgeGenerateRequest,
    KnowledgeGenerateResponse,
    SubjectiveEvaluateRequest,
    SubjectiveEvaluateResponse,
)
from core.rag import rag_manager
from ingest.doc_processor import DocProcessor
from config import CHROMA_DB_DIR

# ==========================================
# 1. 启动时的“自我学习”与“数据去重”机制
# ==========================================
@asynccontextmanager
async def lifespan(app: FastAPI):
    print("🚀 Initializing Agentic Knowledge Base...")
    processor = DocProcessor()

    manual_path = os.path.join(os.path.dirname(__file__), "data", "website_manual.md")
    if os.path.exists(manual_path):
        try:
            print("正在同步网站操作手册...")

            existing_manual = rag_manager.vector_store.get(where={"source": "website_manual"})
            
            # 如果存在旧数据，先将其从 ChromaDB 中删除
            if existing_manual and existing_manual['ids']:
                rag_manager.vector_store.delete(ids=existing_manual['ids'])
                print(f"   已清理旧版手册 (删除了 {len(existing_manual['ids'])} 个分块)")

            # 读取最新手册并重新存入
            manual_docs = processor.process_website_manual(manual_path)
            rag_manager.add_documents(manual_docs)
            print(f"✅ 网站操作手册已更新！(新增 {len(manual_docs)} 个指令分块)")
        except Exception as e:
            print(f"❌ 加载网站操作手册失败: {e}")
    else:
        print(f"⚠️ 未找到操作手册文件: {manual_path}。请确保文件存在以便启用页面跳转功能。")


    yield
    print("🛑 Shutting down AI Backend...")


# ==========================================
# 2. FastAPI 应用初始化
# ==========================================
app = FastAPI(title="Nekova AI Backend (Agentic RAG)", version="3.0", lifespan=lifespan)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# ==========================================
# 3. Agent 角色设定 (注入控制信号协议)
# ==========================================
SHARED_STUDY_SUMMARY_PROMPT = """【学习中心总结专项规则】
1. 当用户想“总结学习情况/分析学习数据/看看最近学得怎么样”时，你必须下发指令跳转学习中心，等待前端补充数据。
   请在回答末尾严格输出以下格式（必须单独占一行）：
   [ACTION: NAVIGATE, path: /study-center, keep_chat: true, followup: study_summary]
2. 当前端消息里已经给出学习中心统计数据(JSON)时，直接给出总结，不再重复下发跳转指令。
3. 总结必须包含：登录天数、学习时长趋势、社区活跃度，并给出3条可执行建议。"""

# =====================================================================
# 2. 专属能力：知识库导航与 UI 控制 (仅限 Nova)
# =====================================================================
NOVA_EXCLUSIVE_CONTROL_PROMPT = """【网站控制权限说明（最高优先级）】
你具备控制当前网站页面的能力。
当你回答用户的问题时，请务必仔细阅读【参考知识库】中提供的内容。如果参考知识库中包含了明确的“跳转路径”或“UI控制指令”，你必须在回答的最后，按照以下严格的格式下发控制信号，以便带领用户直达学习页面。

指令格式严格如下（必须单独占一行，且包裹在[]中）：
[ACTION: NAVIGATE, path: 检索到的路径]
或
[ACTION: UI_CONTROL, command: 检索到的控制命令]

回答示例：
用户：“我想学习一下Python里的字典”
你的回答：“字典就像是一个带标签的收纳盒...（解答）...我已经帮你翻到了字典那一课，我们去看看吧！”
[ACTION: NAVIGATE, path: /course/python?chapter=5]

切记：必须基于知识库中提供的路径进行跳转，绝对不要自己编造路径！"""

# =====================================================================
# 3. 基础人设设定
# =====================================================================
NOVA_ROLE_PROMPT = """你叫 Nova，身份是当前Nekova网站的学习助手。
你的目标是帮助编程初学者理解基础概念。
你的语言风格应该是：亲切、简单、生动，多用比喻。
当进行学习中心总结时，语气可以风趣幽默，但不要过度夸张。"""

NEKA_ROLE_PROMPT = """你叫 Neka，身份是当前Nekova网站的资深全栈开发者。
你的目标是解决复杂的工程问题。
你的语言风格应该是：专业、简洁、直接。
对于代码问题，请提供具有生产级健壮性的代码片段。
当进行学习中心总结时，保持工程化、可执行、目标导向。"""

BINGCHUANCHUAN_ROLE_PROMPT = """你叫 Bingchuanchuan，身份是当前Nekova网站的学术研究员。
你的目标是探讨前沿技术论文、算法原理和深度学习架构。
你的语言风格应该是：学术、严谨、客观。
回答时请尝试引用相关的技术背景或数学公式。
当进行学习中心总结时，强调学习方法、知识结构与长期改进策略。"""

# =====================================================================
# 4. 组装最终的 SYSTEM_PROMPTS
# =====================================================================
SYSTEM_PROMPTS = {
    # Nova = 基础人设 + 专属跳转控制 + 公共总结
    "nova": f"{NOVA_ROLE_PROMPT}\n\n{NOVA_EXCLUSIVE_CONTROL_PROMPT}\n\n{SHARED_STUDY_SUMMARY_PROMPT}",
    
    # Neka & Bingchuanchuan = 基础人设 + 公共总结 (没有专属控制)
    "neka": f"{NEKA_ROLE_PROMPT}\n\n{SHARED_STUDY_SUMMARY_PROMPT}",
    "bingchuanchuan": f"{BINGCHUANCHUAN_ROLE_PROMPT}\n\n{SHARED_STUDY_SUMMARY_PROMPT}",
}

ACTION_BLOCK_RE = re.compile(r"\[ACTION:[^\]]*\]", re.IGNORECASE)
POST_INTENT_KEYWORDS = [
    "发帖", "发布帖子", "写帖子", "写一篇帖子", "写一篇文章", "发一篇帖子", "发一篇文章",
    "帮我发", "帮我发布", "代发", "一键发布", "论坛帖子", "社区帖子", "发布到论坛", "发布到社区",
    "publish post", "美化帖子", "润色帖子", "优化帖子", "重写帖子"
]

POST_INTENT_EN_PATTERNS = [
    r"\bpublish\s+(a\s+)?post\b",
    r"\bcreate\s+(a\s+)?post\b",
    r"\bwrite\s+(a\s+)?post\b",
    r"\bpost\s+(to|in)\s+(the\s+)?(forum|community)\b",
    r"\b(forum|community)\s+post\b",
    r"\b(polish|rewrite|refine|optimize)\s+(this\s+)?post\b",
]

STUDY_SUMMARY_HINTS = [
    "学习中心统计数据",
    "总结我的学习情况并给出建议",
    "登录天数",
    "学习时长趋势",
    "社区活跃度分析",
    "数据如下(json)",
]


def _normalize_text(text: str) -> str:
    return (text or "").strip().lower()


def _is_study_summary_request(query: str) -> bool:
    q = _normalize_text(query)
    if not q:
        return False

    # 前端学习中心会注入固定提示词，命中后强制禁止发帖动作
    return any(hint in q for hint in STUDY_SUMMARY_HINTS)


def _is_auto_post_intent(query: str) -> bool:
    q = _normalize_text(query)
    if not q:
        return False
    if _is_study_summary_request(q):
        return False
    if any(k in q for k in POST_INTENT_KEYWORDS):
        return True
    if any(re.search(pattern, q, re.IGNORECASE) for pattern in POST_INTENT_EN_PATTERNS):
        return True

    # 兜底识别：出现“帖子”且伴随发布/写作/美化相关动词
    if "帖子" in q and any(k in q for k in ["发", "发布", "写", "生成", "润色", "美化", "优化", "改写"]):
        return True

    return False


def _extract_post_topic(query: str) -> str:
    raw = (query or "").strip()
    if not raw:
        return "编程学习经验"

    # 常见需求：Vue 主题直接归一，避免标题与正文跑偏
    lowered = raw.lower()
    if "vue" in lowered or "vue.js" in lowered or "vue3" in lowered:
        return "Vue"

    # 高优先匹配“和X知识相关/和X相关”的表达，避免把“发布一篇”误识别为主题
    explicit_patterns = [
        r"和\s*([A-Za-z0-9_+.#\-\u4e00-\u9fa5]{1,30})\s*(知识)?\s*相关",
        r"有关\s*([A-Za-z0-9_+.#\-\u4e00-\u9fa5]{1,30})\s*(知识)?",
        r"关于\s*([A-Za-z0-9_+.#\-\u4e00-\u9fa5]{1,30})\s*(知识)?",
    ]
    for pattern in explicit_patterns:
        match = re.search(pattern, raw, re.IGNORECASE)
        if match and match.group(1).strip():
            picked = match.group(1).strip()
            if picked.lower() == "java":
                return "Java"
            if picked.lower() == "vue" or picked.lower() == "vue.js" or picked.lower() == "vue3":
                return "Vue"
            return picked

    # 优先提取“主题是/关于/以...为主题”的表达
    patterns = [
        r"主题[是为:]\s*([^，。！？\n]+)",
        r"关于\s*([^，。！？\n]+)",
        r"以\s*([^，。！？\n]+)\s*为主题",
    ]
    for pattern in patterns:
        match = re.search(pattern, raw, re.IGNORECASE)
        if match and match.group(1).strip():
            return match.group(1).strip()

    cleaned = re.sub(r"(请|帮我|麻烦你|给我|能不能|可以吗)", "", raw)
    cleaned = re.sub(r"(发帖|发布帖子|写帖子|一键发布|发布到论坛|发布到社区|美化帖子|润色帖子|优化帖子|重写帖子)", "", cleaned)
    cleaned = re.sub(r"(发布一篇|发一篇|写一篇|一篇|帖子|文章)", "", cleaned)
    cleaned = re.sub(r"(给我|帮我|把|这个|这篇|重新|再|一下|和|相关|有关|知识)", "", cleaned)
    cleaned = re.sub(r"的帖子", "", cleaned)
    cleaned = cleaned.strip(" ：:，,。.!！?？")

    if cleaned.lower() == "java":
        return "Java"
    if cleaned.lower() in ["vue", "vue.js", "vue3"]:
        return "Vue"
    return cleaned or "编程学习经验"


def _strip_markdown_artifacts(text: str) -> str:
    content = (text or "")
    # 去掉常见 Markdown 痕迹，避免论坛正文出现 **、` 等符号
    content = re.sub(r"`{1,3}", "", content)
    content = re.sub(r"\*{1,3}", "", content)
    content = re.sub(r"^\s{0,3}#{1,6}\s*", "", content, flags=re.MULTILINE)
    content = re.sub(r"^\s*[-*+]\s+", "", content, flags=re.MULTILINE)
    content = re.sub(r"\n{3,}", "\n\n", content)
    return content.strip()


def _strip_thinking_artifacts(text: str) -> str:
    content = (text or "")
    # 过滤掉常见“思考过程/推理痕迹”文本，避免进入最终帖子正文
    content = re.sub(r"(?im)^\s*(思考|推理|分析过程|chain[- ]of[- ]thought|cot)[:：].*$", "", content)
    content = re.sub(r"(?im)^\s*(让我想想|我先分析一下|下面是我的思路).*$", "", content)
    content = re.sub(r"\n{3,}", "\n\n", content)
    return content.strip()


def _compose_topic_focused_post(topic: str, query: str) -> str:
    # 统一兜底模板：当大模型生成失败时，所有主题都使用同一框架。
    return (
        f"大家好，这是一篇关于{topic}的实战分享。\n\n"
        f"一、{topic}是什么\n"
        "先用一句话定义问题，再说明它在真实项目中的价值与适用边界。\n\n"
        f"二、如何做好{topic}\n"
        "1. 先做基线版本并记录关键指标。\n"
        "2. 每次只调整一个变量，便于回溯效果。\n"
        "3. 用可观测数据验证优化是否真实有效。\n\n"
        "三、常见误区\n"
        "1. 只追求理论最优，忽略业务场景。\n"
        "2. 一次改动太多，无法定位收益来源。\n"
        "3. 缺少回归测试，导致新问题被引入。\n\n"
        "四、可执行清单\n"
        "1. 确定优化目标与验收标准。\n"
        "2. 制定灰度验证方案。\n"
        "3. 补齐监控与回滚预案。\n\n"
        "欢迎在评论区分享你的实践方案，我会继续补充可复用模板。"
    )


def _parse_post_json_payload(raw_text: str) -> tuple[str, str] | None:
    text = (raw_text or "").strip()
    if not text:
        return None

    # 兼容 ```json ... ``` 包裹
    text = re.sub(r"^```(?:json)?", "", text.strip(), flags=re.IGNORECASE)
    text = re.sub(r"```$", "", text.strip())

    match = re.search(r"\{[\s\S]*\}", text)
    if not match:
        return None

    try:
        payload = json.loads(match.group(0))
    except Exception:
        return None

    title = str(payload.get("title", "")).strip()
    content = str(payload.get("content", "")).strip()
    if not title or not content:
        return None
    return title, content


def _generate_post_payload_with_llm(topic: str, query: str, response_text: str) -> tuple[str, str] | None:
    reference_answer = ACTION_BLOCK_RE.sub("", response_text or "").strip()
    if len(reference_answer) > 700:
        reference_answer = reference_answer[:700]

    prompt = (
        "你是 Nekova 社区内容编辑。请根据用户意图生成一篇可直接发布的中文帖子。\n"
        f"主题关键词：{topic}\n"
        f"用户原始请求：{query}\n"
        "参考回答（可选）：\n"
        f"{reference_answer or '无'}\n\n"
        "硬性要求：\n"
        "1) 标题必须明确、简洁，并与主题强相关；\n"
        "2) 正文必须是可发布内容，不得出现思考、推理、分析过程、免责声明；\n"
        "3) 正文不少于 4 段，包含：概念说明、实践方法、常见误区、行动建议；\n"
        "4) 输出必须是 JSON 对象，且仅输出 JSON，不要输出任何额外文字。\n"
        "输出格式：{\"title\": \"...\", \"content\": \"...\"}"
    )

    try:
        llm_response = rag_manager.llm.invoke([
            SystemMessage(content="你只输出严格 JSON，不输出解释。"),
            HumanMessage(content=prompt),
        ])
        generated_text = getattr(llm_response, "content", "")
        parsed = _parse_post_json_payload(generated_text)
        if not parsed:
            return None
        return parsed
    except Exception:
        return None


def _b64_encode_utf8(text: str) -> str:
    return base64.b64encode((text or "").encode("utf-8")).decode("ascii")


def _build_auto_post_action(query: str, response_text: str) -> str:
    title, content = _build_post_payload(query, response_text)

    return (
        "[ACTION: PUBLISH_POST, "
        f"title_b64: {_b64_encode_utf8(title)}, "
        f"content_b64: {_b64_encode_utf8(content)}]"
    )


def _build_post_payload(query: str, response_text: str) -> tuple[str, str]:
    topic = _extract_post_topic(query)

    generated = _generate_post_payload_with_llm(topic, query, response_text)
    if generated:
        title, content = generated
    else:
        title = f"{topic}知识分享"
        # 兜底：模型生成失败时使用模板，保障功能可用
        content = _compose_topic_focused_post(topic, query)

    title = _strip_thinking_artifacts(_strip_markdown_artifacts(title)).replace("\n", " ").strip(" ：:")[:40]
    if not title:
        title = f"{topic}知识分享"

    # 防止内容过长导致数据库字段风险
    content = _strip_thinking_artifacts(_strip_markdown_artifacts(content))[:1800].rstrip()
    return title, content


def _enforce_post_action(response_text: str, query: str) -> str:
    if not _is_auto_post_intent(query):
        return response_text

    title, content = _build_post_payload(query, response_text)
    assistant_msg = (
        "已根据你的要求生成帖子草稿，请先确认内容：\n\n"
        f"标题：{title}\n\n"
        "正文预览：\n"
        f"{content}\n\n"
        "如果满意，点击下方“一键发布到社区”；如果不满意，可直接说“请更专业/更简洁/补充案例/重写开头”，我会立刻美化后再给你确认。"
    )
    publish_action = (
        "[ACTION: PUBLISH_POST, "
        f"title_b64: {_b64_encode_utf8(title)}, "
        f"content_b64: {_b64_encode_utf8(content)}]"
    )
    return f"{assistant_msg}\n{publish_action}"


def _infer_nova_action_from_query(query: str) -> str | None:
    q = _normalize_text(query)
    if not q:
        return None

    # 优先匹配 DL，避免被 Python 规则误命中
    if any(k in q for k in ["resnet", "残差"]):
        return "[ACTION: NAVIGATE, path: /course/dl?chapter=20]"
    if any(k in q for k in ["反向传播", "损失函数", "loss", "backprop"]):
        return "[ACTION: NAVIGATE, path: /course/dl?chapter=6]"
    if any(k in q for k in ["深度学习", "卷积", "cnn", "神经网络"]):
        return "[ACTION: NAVIGATE, path: /course/dl?chapter=0]"

    # 其次匹配 ML
    if any(k in q for k in ["梯度下降", "gradient descent"]):
        return "[ACTION: NAVIGATE, path: /course/ml?chapter=12]"
    if any(k in q for k in ["线性回归", "linear regression"]):
        return "[ACTION: NAVIGATE, path: /course/ml?chapter=7]"
    if any(k in q for k in ["决策树", "decision tree", "信息熵", "基尼"]):
        return "[ACTION: NAVIGATE, path: /course/ml?chapter=0]"
    if "机器学习" in q:
        return "[ACTION: NAVIGATE, path: /course/ml?chapter=0]"

    # 最后匹配 Python
    if any(k in q for k in ["多线程", "并发"]):
        return "[ACTION: NAVIGATE, path: /course/python?chapter=30]"
    if any(k in q for k in ["面向对象", "类", "class"]):
        return "[ACTION: NAVIGATE, path: /course/python?chapter=22]"
    if any(k in q for k in ["字典", "dict"]):
        return "[ACTION: NAVIGATE, path: /course/python?chapter=5]"
    if any(k in q for k in ["元组", "字符串", "tuple", "string"]):
        return "[ACTION: NAVIGATE, path: /course/python?chapter=3]"
    if any(k in q for k in ["列表", "list"]):
        return "[ACTION: NAVIGATE, path: /course/python?chapter=2]"
    if any(k in q for k in ["python", "基础", "环境"]):
        return "[ACTION: NAVIGATE, path: /course/python?chapter=0]"

    if any(k in q for k in ["太亮", "刺眼", "护眼", "暗黑模式", "深色主题"]):
        return "[ACTION: UI_CONTROL, command: toggle_dark_mode]"

    return None


def _enforce_nova_action(response_text: str, query: str) -> str:
    # 学习中心总结属于独立业务流程，不做覆盖
    if "[ACTION: NAVIGATE, path: /study-center" in (response_text or ""):
        return response_text

    enforced_action = _infer_nova_action_from_query(query)
    if not enforced_action:
        return response_text

    cleaned = ACTION_BLOCK_RE.sub("", response_text or "").rstrip()
    if cleaned:
        return f"{cleaned}\n{enforced_action}"
    return enforced_action


# ==========================================
# 4. 核心 RESTful 接口
# ==========================================

@app.post("/chat", response_model=ChatResponse)
async def chat_endpoint(request: ChatRequest):
    # 🌟 终极调试探头：打印 Java 到底给 Python 传了什么数据！
    print("="*50)
    print(f"🕵️ [DEBUG] 收到来自 SpringBoot 的完整请求:")
    print(f"  -> Agent名称: {request.agent_name}")
    print(f"  -> 请求模式: {request.mode}")
    print(f"  -> 问题内容: {request.query}")
    print("="*50)

    try:
        # 这里会将 "Neka" 转换为 "neka"，去字典匹配。匹配不到才用 nova
        agent_name = request.agent_name.lower()
        system_prompt = SYSTEM_PROMPTS.get(agent_name, SYSTEM_PROMPTS["nova"])
        
        # 获取模式
        mode = getattr(request, "mode", "fast")

        if mode == "expert":
            print(f"\n🚀 触发【专家模式 (Self-RAG)】 | 当前身份: {agent_name.upper()}")
            inputs = {
                "question": request.query,
                "history": request.history,      
                "system_prompt": system_prompt,  # 这里传进去的绝对是 Neka/Bing的提示词
                "documents": [],
                "web_search_needed": False
            }
            result = expert_app.invoke(inputs)
            response_text = result["generation"]
            
        else:
            print(f"\n⚡ 触发【极速模式 (Standard RAG)】 | 当前身份: {agent_name.upper()}")
            response_text = rag_manager.query(request.query, request.history, system_prompt)

        # 发帖动作对全部角色生效，避免当前登录角色不是 Nova 时功能失效
        response_text = _enforce_post_action(response_text, request.query)

        if agent_name == "nova":
            response_text = _enforce_nova_action(response_text, request.query)

        return ChatResponse(response=response_text)

    except Exception as e:
        import traceback
        traceback.print_exc()
        error_msg = str(e)
        if "429" in error_msg or "速率限制" in error_msg or "1302" in error_msg:
            return ChatResponse(response="⏳ 抱歉，当前思考引发了网络限流保护。请您稍等一小会再问我哦！")
        raise HTTPException(status_code=500, detail=error_msg)



@app.delete("/knowledge-base")
async def clear_knowledge_base():
    """
    后台管理接口：一键清空整个向量数据库 (危险操作)
    """
    rag_manager.clear_database()
    return {"message": "Knowledge base cleared successfully."}

# 🌟 新增：导入并注册我们刚刚写的学术工作台路由
try:
    from researcher_workspace.routes import router as researcher_router
    app.include_router(researcher_router)
except Exception as e:
    # 研究员工作台依赖可能在某些本地环境缺失，不应阻塞主 AI 服务启动
    print(f"⚠️ researcher_workspace 路由加载失败，已跳过注册: {e}")

@app.post("/knowledge/generate", response_model=KnowledgeGenerateResponse)
async def generate_knowledge_copy(request: KnowledgeGenerateRequest):
    """
    M3 stub: return deterministic generated copy payload for Java orchestration integration.
    """
    style_prompt = (request.stylePrompt or "").strip()
    title = f"{request.skillId.upper()} 训练副本（Stub）"
    description = "Python stub generated knowledge copy payload. Replace with real Agent output in next phase."

    questions = [
        {
            "id": 1,
            "type": "choice",
            "title": "Stub 题目：流程入口判断",
            "description": "当前为 M3 stub 数据，用于联调验证。",
            "options": ["先读取需求", "直接提交结果"],
            "correct": "先读取需求",
            "references": [],
        }
    ]

    if style_prompt:
        description = f"{description} 风格: {style_prompt}"

    return KnowledgeGenerateResponse(
        ok=True,
        traceId=request.traceId,
        knowledge={
            "title": title,
            "description": description,
            "questions": questions,
        },
        meta={
            "mode": "stub",
            "model": "none",
            "latencyMs": 0,
        },
    )


@app.post("/knowledge/evaluate-subjective", response_model=SubjectiveEvaluateResponse)
async def evaluate_subjective_stub(request: SubjectiveEvaluateRequest):
    """
    M3 stub: deterministic subjective evaluation endpoint.
    """
    answer = (request.answer or "").strip()
    rubric = request.rubric or {}
    min_length = int(rubric.get("minLength", 40)) if str(rubric.get("minLength", "")).strip() else 40
    passed = len(answer) >= min_length
    score = 0.8 if passed else min(0.59, round(len(answer) / max(1, min_length) * 0.59, 2))

    return SubjectiveEvaluateResponse(
        ok=True,
        result={
            "passed": passed,
            "score": score,
            "feedback": "回答覆盖了关键要点。" if passed else "回答长度与覆盖度不足，请补充关键术语。",
            "suggestions": ["补充关键术语", "增加边界条件说明"] if not passed else ["补充一个实战案例"],
            "references": request.references or [],
        },
    )


# ==========================================
# 5. 启动入口
# ==========================================
if __name__ == "__main__":
    import uvicorn
    # 确保数据库存放目录存在
    if not os.path.exists(os.path.dirname(CHROMA_DB_DIR)):
        os.makedirs(os.path.dirname(CHROMA_DB_DIR), exist_ok=True)

    print(f"Starting server... Vector DB located at: {CHROMA_DB_DIR}")
    uvicorn.run(app, host="0.0.0.0", port=8000)