import os

from sqlalchemy import create_engine, Column, Integer, String, Text, JSON, Float, BigInteger, text
from sqlalchemy.engine import make_url
from sqlalchemy.orm import declarative_base
from sqlalchemy.orm import sessionmaker

MYSQL_URL = os.getenv(
    "RESEARCHER_MYSQL_URL",
    "mysql+pymysql://root:@localhost:3306/it_web_researcher?charset=utf8mb4",
)


def _ensure_database_exists(mysql_url: str) -> None:
    url = make_url(mysql_url)
    db_name = url.database
    if not db_name:
        return

    # Connect without selecting a DB first, then create target DB if needed.
    server_url = url.set(database=None)
    bootstrap_engine = create_engine(server_url, echo=False, pool_pre_ping=True)
    safe_db_name = db_name.replace("`", "``")

    with bootstrap_engine.connect() as conn:
        conn.execute(
            text(
                f"CREATE DATABASE IF NOT EXISTS `{safe_db_name}` "
                "DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
            )
        )
        conn.commit()

    bootstrap_engine.dispose()


_ensure_database_exists(MYSQL_URL)

engine = create_engine(MYSQL_URL, echo=False, pool_pre_ping=True)
SessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)
Base = declarative_base()


class AcademicNews(Base):
    __tablename__ = "researcher_news"
    id           = Column(Integer, primary_key=True, index=True)
    category     = Column(String(50),  nullable=False)
    title        = Column(String(255), nullable=False)
    title_origin = Column(String(255))   # 🌟 英文原标题
    source_name  = Column(String(100))   # 🌟 来源：量子位 / arXiv / The Gradient
    desc         = Column(Text,        nullable=False)
    time_label   = Column(String(50))
    timestamp    = Column(BigInteger)
    heat         = Column(Integer, default=80)
    url          = Column(String(255))


class AcademicPaper(Base):
    """全景工作台文献表"""
    __tablename__ = "researcher_papers"

    id                 = Column(Integer, primary_key=True, index=True)
    title              = Column(String(255), nullable=False)
    origin_title       = Column(String(255))
    year               = Column(String(20))
    domain             = Column(String(100))
    cover_url          = Column(String(500))
    pdf_url            = Column(String(500))
    nodes              = Column(JSON)
    experiment_docker  = Column(Text)
    benchmarks         = Column(JSON)
    ablations          = Column(JSON)

class ResearcherStats(Base):
    """研究员个人学习大盘积分表"""
    __tablename__ = "researcher_stats"

    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(Integer, unique=True, index=True, nullable=False) # 绑定用户的真实 ID
    papers = Column(Integer, default=0)       # 文献精读解析
    experiments = Column(Integer, default=0)  # 高保真复现
    math = Column(Integer, default=0)         # 底层推导掌握
    nodes = Column(Integer, default=0)        # 知识脉络扩展

# ... 下面的 init_db 等代码保持不变 ...

class ResearcherScore(Base):
    """
    🌟 研究员积分表 —— 榜单数据源
    每次用户完成答题 / 实验触发 action 时写入一条记录
    榜单接口直接 GROUP BY user_name 聚合 SUM(score)
    """
    __tablename__ = "researcher_scores"

    id          = Column(Integer, primary_key=True, index=True)
    user_id     = Column(Integer,     nullable=False, index=True)
    user_name   = Column(String(100), nullable=False)
    action_type = Column(String(50))   # read_paper / run_experiment / quiz_pass …
    score       = Column(Float, default=1.0)
    created_at  = Column(BigInteger)   # 时间戳

class GlobalBenchmark(Base):
    """全局基准测试榜单表 (Leaderboard)"""
    __tablename__ = "researcher_leaderboard"

    id = Column(Integer, primary_key=True, index=True)
    rank_num = Column(Integer, nullable=False)      # 排名 (1, 2, 3...)
    team_name = Column(String(100), nullable=False) # 模型/团队名称
    score = Column(String(20), nullable=False)      # 得分
    percent = Column(Float, nullable=False)         # 进度条百分比
    url = Column(String(255))                       # 模型详情外链

def init_db():
    print("⏳ 正在检查并创建研究员专属数据表...")
    Base.metadata.create_all(bind=engine)
    print("✅ researcher_news / researcher_papers / researcher_scores 准备就绪！")


def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()


if __name__ == "__main__":
    init_db()