from fastapi import APIRouter, Depends, Body
from sqlalchemy.orm import Session
from sqlalchemy import func
import time
from pydantic import BaseModel
from .database import get_db, AcademicPaper, AcademicNews, ResearcherScore,GlobalBenchmark, ResearcherStats 
from config import ZHIPU_API_KEY
router = APIRouter(prefix="/api/researcher", tags=["Researcher Workspace"])

# 🌟 1. 定义前端发来加分请求的格式
class StatUpdateRequest(BaseModel):
    user_id: int
    action_type: str  # 'papers', 'experiments', 'math' 或 'nodes'

# 🌟 2. 接口：获取某个用户的当前积分
@router.get("/stats/{user_id}")
def get_user_stats(user_id: int, db: Session = Depends(get_db)):
    stats = db.query(ResearcherStats).filter(ResearcherStats.user_id == user_id).first()
    # 如果这个新用户从来没记录过，自动帮他建一条全 0 的记录
    if not stats:
        stats = ResearcherStats(user_id=user_id, papers=0, experiments=0, math=0, nodes=0)
        db.add(stats)
        db.commit()
        db.refresh(stats)
        
    return {
        "papers": stats.papers,
        "experiments": stats.experiments,
        "math": stats.math,
        "nodes": stats.nodes
    }

# 🌟 3. 接口：给用户加分！
@router.post("/stats/update")
def update_user_stats(req: StatUpdateRequest, db: Session = Depends(get_db)):
    stats = db.query(ResearcherStats).filter(ResearcherStats.user_id == req.user_id).first()
    if not stats:
        stats = ResearcherStats(user_id=req.user_id, papers=0, experiments=0, math=0, nodes=0)
        db.add(stats)
    
    # 根据前端发来的动作类型，给对应的字段 +1
    if req.action_type == 'papers':
        stats.papers += 1
    elif req.action_type == 'experiments':
        stats.experiments += 1
    elif req.action_type == 'math':
        stats.math += 1
    elif req.action_type == 'nodes':
        stats.nodes += 1
        
    db.commit()
    return {"message": "积分同步成功！", "current_val": getattr(stats, req.action_type)}

# ==========================================
# 🌟 论文列表（原有接口，保持不动）
# ==========================================
@router.get("/papers")
def get_featured_papers(db: Session = Depends(get_db)):
    papers = db.query(AcademicPaper).order_by(AcademicPaper.id.desc()).all()
    return [
        {
            "id": p.id,
            "title": p.title,
            "originTitle": p.origin_title,
            "year": p.year,
            "domain": p.domain,
            "cover": p.cover_url,
            "pdf_url": p.pdf_url,
            "nodes": p.nodes or [],
            "experiment": {
                "docker":     p.experiment_docker or "",
                "benchmarks": p.benchmarks or [],
                "ablations":  p.ablations or [],
            }
        }
        for p in papers
    ]


# ==========================================
# 🌟 新闻动态：直接查 DB，最新 4 条
# ==========================================

# 根据 category 派生图标配置，保持前端零改动
_ICON_MAP = {
    "开源大模型": ("box",       "bg-blue-50 dark:bg-blue-900/20 group-hover:bg-blue-100",    "text-blue-600 dark:text-blue-400"),
    "行业趋势":   ("lightning", "bg-amber-50 dark:bg-amber-900/20 group-hover:bg-amber-100", "text-amber-600 dark:text-amber-400"),
    "具身智能":   ("globe",     "bg-emerald-50 dark:bg-emerald-900/20 group-hover:bg-emerald-100", "text-emerald-600 dark:text-emerald-400"),
    "核心算法":   ("chip",      "bg-violet-50 dark:bg-violet-900/20 group-hover:bg-violet-100",   "text-violet-600 dark:text-violet-400"),
}
_DEFAULT_ICON = ("chip", "bg-slate-50 dark:bg-slate-800 group-hover:bg-slate-100", "text-slate-600 dark:text-slate-400")

@router.get("/feeds")
def get_feeds(db: Session = Depends(get_db)):
    news_rows = (
        db.query(AcademicNews)
        .order_by(AcademicNews.timestamp.desc())
        .limit(4)
        .all()
    )
    result = []
    for n in news_rows:
        icon_type, bg_class, color_class = _ICON_MAP.get(n.category, _DEFAULT_ICON)
        result.append({
            "id":              n.id,
            "tag":             n.category,
            "time":            n.time_label or "刚刚",
            "title":           n.title,
            "desc":            n.desc,
            "icon_type":       icon_type,
            "icon_bg_class":   bg_class,
            "icon_color_class": color_class,
        })
    return result

@router.get("/leaderboard")
def get_global_leaderboard(db: Session = Depends(get_db)):
    """获取 Hugging Face 全球下载榜"""
    leaders = db.query(GlobalBenchmark).order_by(GlobalBenchmark.rank_num.asc()).all()
    return[
        {
            "id": l.id,
            "name": l.team_name,  # 🌟 把数据库的 team_name 映射为前端的 name
            "score": l.score,
            "percent": l.percent,
            "url": l.url          # 🌟 模型跳转的外链
        }
        for l in leaders
    ]


# ==========================================
# 🌟 写入积分（供其他模块调用）
# ==========================================
@router.post("/scores")
def add_score(user_id: int, user_name: str, action_type: str, score: float = 1.0, db: Session = Depends(get_db)):
    record = ResearcherScore(
        user_id=user_id,
        user_name=user_name,
        action_type=action_type,
        score=score,
        created_at=int(time.time())
    )
    db.add(record)
    db.commit()
    return {"status": "ok"}


from fastapi import HTTPException

# 🌟 全量新闻（供 NewsFeedView 使用，支持分类过滤）
@router.get("/feeds/all")
def get_all_feeds(category: str = None, db: Session = Depends(get_db)):
    query = db.query(AcademicNews).order_by(AcademicNews.timestamp.desc())
    if category and category != "全部动态":
        query = query.filter(AcademicNews.category == category)
    rows = query.limit(50).all()
    return [_format_news(n) for n in rows]


# 🌟 单条新闻详情（供 NewsDetailView 使用）
@router.get("/feeds/{news_id}")
def get_feed_detail(news_id: int, db: Session = Depends(get_db)):
    n = db.query(AcademicNews).filter(AcademicNews.id == news_id).first()
    if not n:
        raise HTTPException(status_code=404, detail="新闻不存在")
    return _format_news(n)


# 🌟 抽取公共格式化函数，消除重复代码
def _format_news(n: AcademicNews) -> dict:
    icon_type, bg_class, color_class = _ICON_MAP.get(n.category, _DEFAULT_ICON)
    return {
        "id":               n.id,
        "tag":              n.category,
        "time":             n.time_label or "刚刚",
        "title":            n.title,
        "title_origin":     getattr(n, "title_origin", "") or "",  # 英文原标题
        "source_name":      getattr(n, "source_name", "") or "未知来源",  # 来源名
        "desc":             n.desc,
        "url":              n.url or "",
        "heat":             n.heat or 0,
        "timestamp":        n.timestamp or 0,
        "icon_type":        icon_type,
        "icon_bg_class":    bg_class,
        "icon_color_class": color_class,
    }

# 🌟 每日学术名言：GLM-4 实时生成
@router.get("/quote")
def get_daily_quote():
    import requests as req_lib
    
    # 直接调用智谱 API
    try:
        resp = req_lib.post(
            "https://open.bigmodel.cn/api/paas/v4/chat/completions",
            headers={
                "Authorization": f"Bearer {ZHIPU_API_KEY}",
                "Content-Type": "application/json"
            },
            json={
                "model": "glm-4",
                "messages": [{
                    "role": "user",
                    "content": """请随机生成一句关于科学探索、学术研究或人工智能的经典名言或你自己创作的深刻语句。
要求：
1. 必须是中文，可以在句尾附上英文作者名（如果有出处）
2. 风格：深邃、充满哲理、激励研究者继续探索
3. 长度：30-60字之间
4. 严格只输出名言本身，不要任何解释、引号或前缀

示例风格（不要输出这个）：真正的发现之旅，不在于找到新的风景，而在于拥有全新的眼光。— Marcel Proust"""
                }],
                "temperature": 0.9,
                "max_tokens": 100,
            },
            timeout=10,
        )
        resp.raise_for_status()
        quote = resp.json()["choices"][0]["message"]["content"].strip()
        return {"quote": quote}
    except Exception as e:
        # 兜底：随机返回预设名言，保证接口永不挂
        import random
        fallbacks = [
            "科学的本质是提问，而非回答。每一个答案都是下一个问题的起点。",
            "我们所知道的是一滴水，我们不知道的是一片海洋。— Isaac Newton",
            "想象力比知识更重要。知识是有限的，而想象力概括着世界的一切。— Albert Einstein",
            "在人工智能的时代，最珍贵的不是算力，而是提出正确问题的能力。",
            "每一篇论文都是人类认知边界上的一块砖，渺小却不可或缺。",
        ]
        return {"quote": random.choice(fallbacks)}