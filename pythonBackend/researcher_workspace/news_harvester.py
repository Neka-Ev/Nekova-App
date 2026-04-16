"""
🤖 AI 学术新闻全自动收割机 v2 (多源 RSS + GLM-4 相关性过滤版)
运行：python researcher_workspace/news_harvester.py
"""
import json, time, re, email.utils, urllib.request
import xml.etree.ElementTree as ET
from zhipuai import ZhipuAI
from database import SessionLocal, AcademicNews

# ==========================================
# 1. 配置
# ==========================================
import os
ZHIPU_API_KEY = os.environ.get("ZHIPUAI_API_KEY", "acf6fc89244445b7a81f3174ebfb8488.xJcxAUCiWbnDarAZ")
client = ZhipuAI(api_key=ZHIPU_API_KEY)

HEADERS = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"}

# 🌟 多源 RSS 配置（全部为公开稳定源）
RSS_SOURCES = [
    # 中文科技媒体
    {
        "name": "量子位",
        "url":  "https://www.qbitai.com/feed",
    },
    {
        "name": "机器之心",
        "url":  "https://www.jiqizhixin.com/rss.atom",  # Atom 格式，XML 合法
    },
    # 英文顶级 AI 资讯（arXiv 每日 cs.AI 摘要）
    {
        "name": "arXiv cs.AI",
        "url":  "https://rss.arxiv.org/rss/cs.AI",
    },
    {
        "name": "arXiv cs.LG",
        "url":  "https://rss.arxiv.org/rss/cs.LG",
    },
    # MIT Technology Review AI 频道
    {
        "name": "MIT Tech Review",
        "url":  "https://www.technologyreview.com/feed/",
    },
    # The Gradient（顶级 AI 研究博客）
    {
        "name": "The Gradient",
        "url":  "https://thegradient.pub/rss/",
    },
]

# 🚫 硬性关键词黑名单：命中任意一个直接丢弃，不用浪费 GLM-4 token
BLACKLIST_KEYWORDS = [
    "死亡威胁", "燃烧瓶", "离婚", "婚姻", "绯闻", "八卦",
    "股价", "裁员补偿", "诉讼", "逮捕", "事故", "车祸",
    "明星", "网红", "直播带货", "综艺", "选秀",
    "death threat", "lawsuit", "arrested", "celebrity",
]

# ✅ 硬性关键词白名单：命中才允许进入（技术相关词）
# 文章标题或摘要中至少含有其中一个，才认为与 AI/学术相关
WHITELIST_KEYWORDS = [
    # 中文
    "模型", "算法", "论文", "开源", "大模型", "神经网络", "机器学习",
    "深度学习", "强化学习", "具身", "机器人", "视觉", "推理", "训练",
    "数据集", "基准", "框架", "架构", "研究", "实验", "参数", "推理",
    "Agent", "多模态", "扩散", "生成", "语言模型", "芯片", "计算",
    # 英文
    "model", "neural", "learning", "paper", "benchmark", "dataset",
    "diffusion", "transformer", "llm", "agent", "robot", "vision",
    "training", "inference", "open source", "arxiv", "research",
]


def _time_label(pub_ts: float) -> str:
    diff = time.time() - pub_ts
    if diff < 3600:    return "刚刚"
    if diff < 86400:   return f"{int(diff/3600)} 小时前"
    if diff < 172800:  return "昨天"
    if diff < 604800:  return f"{int(diff/86400)} 天前"
    return "本周"


def _strip_html(text: str) -> str:
    return re.sub(r"<[^>]+>", "", text or "").strip()


# ==========================================
# 2. RSS 抓取器：兼容 RSS 2.0 和 Atom 格式
# ==========================================
def fetch_rss(source: dict, limit: int = 6) -> list:
    print(f"  📡 抓取 [{source['name']}]...", end=" ")
    try:
        req  = urllib.request.Request(source["url"], headers=HEADERS)
        resp = urllib.request.urlopen(req, timeout=12)
        xml_data = resp.read()
    except Exception as e:
        print(f"❌ 网络失败: {e}")
        return []

    try:
        root = ET.fromstring(xml_data)
    except ET.ParseError as e:
        print(f"❌ XML 解析失败: {e}")
        return []

    articles = []
    ns_atom  = "http://www.w3.org/2005/Atom"

    # —— 判断是 Atom 还是 RSS ——
    if root.tag == f"{{{ns_atom}}}feed" or "feed" in root.tag:
        # Atom 格式（机器之心 .atom）
        entries = root.findall(f"{{{ns_atom}}}entry")[:limit]
        for entry in entries:
            title   = _strip_html(entry.findtext(f"{{{ns_atom}}}title") or "")
            link_el = entry.find(f"{{{ns_atom}}}link")
            link    = (link_el.get("href") if link_el is not None else "") or ""
            summary = _strip_html(entry.findtext(f"{{{ns_atom}}}summary") or
                                  entry.findtext(f"{{{ns_atom}}}content") or "")
            pub_raw = entry.findtext(f"{{{ns_atom}}}updated") or \
                      entry.findtext(f"{{{ns_atom}}}published") or ""
            try:
                from datetime import datetime, timezone
                pub_ts = datetime.fromisoformat(pub_raw.replace("Z", "+00:00")).timestamp()
            except Exception:
                pub_ts = time.time()

            if title and link:
                articles.append({"title": title, "desc": summary[:300],
                                  "url": link, "source": source["name"],
                                  "timestamp": pub_ts})
    else:
        # RSS 2.0 格式（量子位、arXiv、MIT 等）
        channel = root.find("channel")
        items   = (channel or root).findall("item")[:limit]
        for item in items:
            title   = _strip_html(item.findtext("title") or "")
            link    = (item.findtext("link") or "").strip()
            desc    = _strip_html(item.findtext("description") or
                                  item.findtext("summary") or "")
            pub_raw = item.findtext("pubDate") or ""
            try:
                pub_ts = email.utils.parsedate_to_datetime(pub_raw).timestamp()
            except Exception:
                pub_ts = time.time()

            if title and link:
                articles.append({"title": title, "desc": desc[:300],
                                  "url": link, "source": source["name"],
                                  "timestamp": pub_ts})

    print(f"✅ 获得 {len(articles)} 篇")
    return articles


# ==========================================
# 3. 本地硬过滤：黑白名单双重校验（不消耗 API）
# ==========================================
def hard_filter(articles: list) -> list:
    passed = []
    for a in articles:
        text = (a["title"] + " " + a["desc"]).lower()

        # 黑名单：命中直接丢弃
        if any(kw.lower() in text for kw in BLACKLIST_KEYWORDS):
            print(f"  🚫 黑名单过滤: {a['title'][:40]}")
            continue

        # 白名单：至少命中一个技术关键词
        if not any(kw.lower() in text for kw in WHITELIST_KEYWORDS):
            print(f"  ⚠️  无关内容过滤: {a['title'][:40]}")
            continue

        passed.append(a)

    return passed


# ==========================================
# 4. GLM-4 精细化萃取（已通过硬过滤的才进来）
# ==========================================
def enrich_with_llm(article: dict) -> dict | None:
    prompt = f"""
你是一个 AI 学术资讯编辑，专注于人工智能技术领域。
我给你一篇来自"{article['source']}"的最新文章，请完成以下任务：

1. relevance_score：AI/ML 学术相关度分（0-10）
2. title_zh：如果标题是英文，翻译成吸引人的中文标题（15字以内）；如果已是中文则直接优化
3. category：从以下四个中选一个：开源大模型、行业趋势、具身智能、核心算法
4. desc：用 100 字以内精炼【中文】写摘要，人名/模型名可保留英文，其余全部中文
5. heat：热度分 60-99 的整数

严格按以下 JSON 格式输出：
{{"relevance_score": 8, "title_zh": "中文标题", "category": "...", "desc": "...", "heat": 85}}

文章标题：{article['title']}
原始摘要：{article['desc'][:300]}
"""
    try:
        resp = client.chat.completions.create(
            model="glm-4",
            messages=[{"role": "user", "content": prompt}],
            temperature=0.2,
        )
        raw  = resp.choices[0].message.content.strip()
        raw  = raw.replace("```json", "").replace("```", "").strip()
        data = json.loads(raw)

        if int(data.get("relevance_score", 0)) < 5:
            print(f"    🤖 GLM-4 判定无关 (score={data.get('relevance_score')}): {article['title'][:40]}")
            return None

        return {
            **article,
            # 🌟 title 替换为中文，原英文标题保存到 title_origin
            "title":      data.get("title_zh") or article["title"],
            "title_origin": article["title"],
            "category":   data.get("category", "核心算法"),
            "desc":       data.get("desc", article["desc"])[:200],
            "heat":       int(data.get("heat", 75)),
            "time_label": _time_label(article["timestamp"]),
        }
    except Exception as e:
        print(f"    ❌ GLM-4 萃取失败: {e}")
        return {
            **article,
            "title_origin": article["title"],
            "category":   "核心算法",
            "desc":       article["desc"][:200],
            "heat":       70,
            "time_label": _time_label(article["timestamp"]),
        }


# ==========================================
# 5. 写入数据库
# ==========================================
def save_to_db(enriched: list):
    db = SessionLocal()
    try:
        db.query(AcademicNews).delete()
        for item in enriched:
            db.add(AcademicNews(
                category   = item["category"],
                title      = item["title"],          # 中文标题
                desc       = item["desc"],
                url        = item["url"],
                time_label = item["time_label"],
                timestamp  = int(item["timestamp"]),
                heat       = item["heat"],
                # 🌟 新增两个字段
                source_name  = item.get("source", ""),          # 来源名称
                title_origin = item.get("title_origin", ""),    # 英文原标题
            ))
        db.commit()
        print(f"✅ 成功写入 {len(enriched)} 条！")
    except Exception as e:
        db.rollback()
        print(f"❌ 写入失败: {e}")
    finally:
        db.close()


# ==========================================
# 6. 主流水线
# ==========================================
if __name__ == "__main__":
    print("🚀 AI 学术新闻收割机 v2 启动...\n")

    # 第一步：多源 RSS 并发抓取
    print("=" * 50)
    print("【第一步】多源 RSS 抓取")
    print("=" * 50)
    all_raw = []
    for source in RSS_SOURCES:
        all_raw.extend(fetch_rss(source, limit=5))

    # 去重（相同 URL）
    seen, deduped = set(), []
    for a in all_raw:
        if a["url"] not in seen:
            seen.add(a["url"])
            deduped.append(a)

    # 按时间倒序
    deduped.sort(key=lambda x: x["timestamp"], reverse=True)
    print(f"\n📦 去重后共 {len(deduped)} 篇原料\n")

    # 第二步：本地硬过滤（黑白名单，零 API 消耗）
    print("=" * 50)
    print("【第二步】黑白名单硬过滤")
    print("=" * 50)
    filtered = hard_filter(deduped)
    print(f"\n✅ 通过硬过滤: {len(filtered)} 篇\n")

    # 第三步：取前 10 篇喂给 GLM-4 精细萃取
    print("=" * 50)
    print("【第三步】GLM-4 精细萃取 + 相关度二次过滤")
    print("=" * 50)
    targets  = filtered[:10]
    enriched = []
    for i, article in enumerate(targets):
        print(f"[{i+1}/{len(targets)}] {article['title'][:45]}...")
        result = enrich_with_llm(article)
        if result:
            enriched.append(result)
        time.sleep(2)

    # 第四步：写入数据库（最多保留 8 条）
    print(f"\n{'='*50}")
    print("【第四步】写入数据库")
    print("=" * 50)
    save_to_db(enriched[:8])

    print(f"\n🏁 收割完毕！共入库 {len(enriched[:8])} 条高质量 AI 学术动态！")