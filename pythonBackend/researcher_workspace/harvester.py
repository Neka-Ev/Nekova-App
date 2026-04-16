import json
import time
from zhipuai import ZhipuAI
from database import SessionLocal, AcademicPaper, AcademicNews

# ==========================================
# 1. 配置智谱 AI 客户端
# ==========================================
# ⚠️ 极其重要：请在这里填入你们的智谱 API KEY
import os
ZHIPU_API_KEY = "acf6fc89244445b7a81f3174ebfb8488.xJcxAUCiWbnDarAZ"

# 直接传入变量
client = ZhipuAI(api_key=ZHIPU_API_KEY)

# ==========================================
# 2. 核心大模型萃取引擎 (LLM Parser)
# ==========================================
def extract_paper_with_llm(origin_title: str, abstract: str, pdf_url: str, cover_url: str):
    print(f"🤖 正在呼叫智谱 GLM 大模型深度解析论文：《{origin_title}》...")
    
    prompt = f"""
    你是一个顶级的 AI 算法架构师。我将给你一篇最新英文论文的标题和摘要。
    请你深入理解这篇论文，并【严格按照以下 JSON 格式】输出拆解结果。
    
    要求：
    1. title：翻译并起一个极具极客感和吸引力的中文标题（15字以内）。
    2. nodes：拆解出 3 个核心节点（研究动机、核心架构、伪代码实现）。
    3. experiment_docker：写一段看起来很专业的复现这篇论文的 Linux/Docker/Python 部署命令。
    4. ablations：推演 2-3 个合理的消融实验数据（要有 percent 百分比，100是满分）。
    5. 不要输出任何解释性的废话，也不要输出 ```json 标记，必须直接输出可以被 json.loads() 解析的纯 JSON 字符串！

    论文标题：{origin_title}
    论文摘要：{abstract}

    必须输出的 JSON 结构模板：
    {{
        "title": "中文标题",
        "domain": "所属领域 (如大模型/CV等)",
        "year": "2025",
        "nodes":[
            {{ "id": "n1", "title": "研究动机", "desc": "...", "content": "" }},
            {{ "id": "n2", "title": "核心架构", "desc": "...", "content": "这里写伪代码或公式" }}
        ],
        "experiment_docker": "conda create -n ...",
        "benchmarks":[
            {{ "name": "核心测试集", "metric": "Accuracy", "value": 92.5, "isSOTA": true }}
        ],
        "ablations":[
            {{ "id": "base", "name": "完整模型", "score": "92.5", "percent": 100, "desc": "完整架构表现..." }},
            {{ "id": "v2", "name": "去掉某核心模块", "score": "70.1", "percent": 75, "desc": "性能断崖式下跌..." }}
        ]
    }}
    """

    try:
        response = client.chat.completions.create(
            model="glm-4",  # 使用 GLM-4 模型
            messages=[{"role": "user", "content": prompt}],
            temperature=0.1 # 极低的温度保证 JSON 格式的稳定性
        )
        
        # 清洗 LLM 返回的文本，防止带有 Markdown 代码块标记
        raw_text = response.choices[0].message.content
        clean_text = raw_text.replace("```json", "").replace("```", "").strip()
        
        parsed_data = json.loads(clean_text)
        print(f"✅ 大模型解析成功！生成的中文标题为：【{parsed_data['title']}】")
        return parsed_data

    except Exception as e:
        print(f"❌ 大模型解析失败: {e}")
        print("返回的原始文本为:", raw_text if 'raw_text' in locals() else "无")
        return None

# ==========================================
# 3. 数据入库逻辑
# ==========================================
def save_paper_to_db(parsed_json: dict, origin_title: str, pdf_url: str, cover_url: str):
    db = SessionLocal()
    try:
        # 检查数据库中是否已经有这篇论文了
        existing = db.query(AcademicPaper).filter(AcademicPaper.origin_title == origin_title).first()
        if existing:
            print(f"⚠️ 数据库中已存在《{origin_title}》，跳过插入。")
            return

        new_paper = AcademicPaper(
            title=parsed_json.get("title", "未命名论文"),
            origin_title=origin_title,
            year=parsed_json.get("year", "2025"),
            domain=parsed_json.get("domain", "AI"),
            cover_url=cover_url,
            pdf_url=pdf_url,
            nodes=parsed_json.get("nodes",[]),
            experiment_docker=parsed_json.get("experiment_docker", ""),
            benchmarks=parsed_json.get("benchmarks", []),
            ablations=parsed_json.get("ablations",[])
        )
        db.add(new_paper)
        db.commit()
        print(f"💾 成功！已将《{parsed_json['title']}》完整全景数据存入 MySQL 数据库！")
        
    except Exception as e:
        db.rollback()
        print(f"❌ 存入数据库失败: {e}")
    finally:
        db.close()

# ==========================================
# 4. 主执行入口，自动抓取引擎：连接 ArXiv 全球学术核心库
# ==========================================
import urllib.request
import xml.etree.ElementTree as ET
import random
def fetch_latest_arxiv_papers(max_results=3):
    print("📡 正在直连 ArXiv 开放 API，猎取今日最新 AI 前沿论文...")
    
    # 🌟 修复：将 sortOrder=desc 改为严格的 sortOrder=descending
    url = f"http://export.arxiv.org/api/query?search_query=cat:cs.AI&sortBy=submittedDate&sortOrder=descending&max_results={max_results}"

    cover_pool =[
        "https://images.unsplash.com/photo-1620825937374-87fc7d6bddc2?auto=format&fit=crop&w=1600&q=80",
        "https://images.unsplash.com/photo-1677442135703-1787eea5ce01?auto=format&fit=crop&w=1600&q=80",
        "https://images.unsplash.com/photo-1655720828018-edd2daec9349?auto=format&fit=crop&w=1600&q=80",
        "https://images.unsplash.com/photo-1686191128892-3b37add4c844?auto=format&fit=crop&w=1600&q=80",
        "https://images.unsplash.com/photo-1558618666-fcd25c85cd64?auto=format&fit=crop&w=1600&q=80",
        "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?auto=format&fit=crop&w=1600&q=80"
    ]

    papers =[]
    try:
        # 🌟 修复：加上真实的浏览器请求头，防止被 ArXiv 当成恶意脚本拦截
        req = urllib.request.Request(
            url, 
            headers={'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36'}
        )
        response = urllib.request.urlopen(req, timeout=15)
        xml_data = response.read()
        root = ET.fromstring(xml_data)

        namespace = {'atom': 'http://www.w3.org/2005/Atom'}
        for entry in root.findall('atom:entry', namespace):
            title = entry.find('atom:title', namespace).text.replace('\n', ' ').strip()
            abstract = entry.find('atom:summary', namespace).text.replace('\n', ' ').strip()

            id_url = entry.find('atom:id', namespace).text
            pdf_url = id_url.replace('/abs/', '/pdf/') + ".pdf"

            papers.append({
                "origin_title": title,
                "abstract": abstract,
                "pdf_url": pdf_url,
                "cover_url": random.choice(cover_pool)
            })
            print(f"  📥 成功捕获: {title[:60]}...")

        return papers
    except Exception as e:
        print(f"❌ ArXiv 抓取失败: {e}")
        return

# ==========================================
# 4. 主执行入口 (现在是全自动智能工厂了！)
# ==========================================
if __name__ == "__main__":
    print("🚀 启动全网学术巡航与 AI 萃取流水线...")
    
    # 第一步：自动去 ArXiv 抓取今天最新的 3 篇论文
    daily_papers = fetch_latest_arxiv_papers(max_results=3)
    
    if not daily_papers:
        print("⚠️ 今日未抓取到有效论文，流水线终止。")
    else:
        # 第二步：把抓到的新论文，逐个丢给智谱 GLM 大模型进行“粉碎式提炼”！
        for paper in daily_papers:
            print("-" * 50)
            
            result_json = extract_paper_with_llm(
                origin_title=paper["origin_title"],
                abstract=paper["abstract"],
                pdf_url=paper["pdf_url"],
                cover_url=paper["cover_url"]
            )
            
            # 第三步：大模型萃取成功后，自动存入 MySQL 数据库！
            if result_json:
                save_paper_to_db(
                    parsed_json=result_json,
                    origin_title=paper["origin_title"],
                    pdf_url=paper["pdf_url"],
                    cover_url=paper["cover_url"]
                )
            
            # 优雅的延时，防止触发智谱 API 的并发限制
            time.sleep(3)
            
    print("🏁 本次自动化数据流水线执行完毕！前端的文献大盘已自动更新！")