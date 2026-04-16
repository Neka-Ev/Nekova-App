# Python Backend Linux 终端部署指南（Docker Compose）

本文用于把 `pythonBackend` 部署到另一台 Linux 服务器，并让 SpringBoot 服务通过网络访问 Python 服务。

> 说明：
> - `python-main` 对应 `pythonBackend/main.py`
> - `python-developer` 对应 `pythonBackend/developer/app.py`
> - 两个服务会共用同一份向量数据库目录 `data/chromadb`

---

## 1. 部署前准备

请确认服务器满足以下条件：

- 已安装 Docker Engine
- 已安装 Docker Compose 插件
- 已安装 Git（如果要直接在服务器上 `git pull`）
- 已放行部署端口

推荐至少开放：

- `22`：SSH
- `18080`：Python 主服务（`/chat`、`/knowledge/*`）
- `18081`：Python developer 服务（`/developer/knowledge/*`）

如果你后续会使用 Nginx/Apache 反代，也可以只对外开放反代端口，但 Python 服务端口仍建议先在安全组里放行，便于排障。

---

## 2. 目录说明

建议把项目放到类似路径：

```bash
/opt/IT-Web
```

本次新增的 Python 部署文件位于：

```text
pythonBackend/Dockerfile/
  ├── Dockerfile
  ├── docker.yml
  ├── rebuild_stack.sh
  └── DEPLOY_PYTHON_BACKEND_DOCKER_COMPOSE.md
```

---

## 3. 镜像与服务结构

Compose 默认会启动四个核心容器：

0. `researcher-mysql`
   - MySQL 8.0，仅供 Python 侧 researcher 模块使用
   - 容器内监听 `3306`
   - 默认映射 `127.0.0.1:13306`（仅本机调试，不对公网开放）

1. `python-main`
   - 容器内监听 `8000`
   - 对外映射为 `18080`
   - 提供 `POST /chat`
   - 提供 `POST /knowledge/generate`
   - 提供 `POST /knowledge/evaluate-subjective`
   - 提供 `POST /ingest/pdf`
   - 提供 `DELETE /knowledge-base`

2. `python-developer`
   - 容器内监听 `8001`
   - 对外映射为 `18081`
   - 提供 `GET /health`
   - 提供 `POST /developer/knowledge/generate`
   - 提供 `POST /developer/knowledge/evaluate-subjective`
   - 提供 `POST /developer/knowledge/evaluate-code-fill`

3. `python-researcher-sync`
   - 容器启动时先执行 `python researcher_workspace/database.py`
   - 然后立即执行一次 researcher 数据同步任务
   - 随后进入每日定时（默认 `04:00`）
   - 当前自动任务仅包含：`benchmark_scraper.py`、`harvester.py`、`news_harvester.py`

> 说明：`researcher_workspace` 默认使用本地 `researcher-mysql`，不再依赖 SpringBoot 服务器的 MySQL。

---

## 4. 上传代码到服务器

示例：

```bash
cd /opt
git clone <你的仓库地址> IT-Web
cd /opt/IT-Web
```

如果仓库已存在：

```bash
cd /opt/IT-Web
git pull
```

确认下面文件存在：

- `pythonBackend/main.py`
- `pythonBackend/developer/app.py`
- `pythonBackend/Dockerfile/Dockerfile`
- `pythonBackend/Dockerfile/docker.yml`
- `pythonBackend/Dockerfile/rebuild_stack.sh`

---

## 5. 配置环境变量

你可以选择临时导出，或者在 `pythonBackend/Dockerfile/.env` 中保存。

### 5.1 临时导出

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
export ZHIPU_API_KEY='你的模型 Key'
export ZHIPU_BASE_URL='https://api.deepseek.com/v1'
export ZHIPU_MODEL='deepseek-chat'
export DEVELOPER_AGENT_ENABLE_LLM='1'
export PYTHON_MAIN_HOST_PORT='18080'
export PYTHON_DEVELOPER_HOST_PORT='18081'
export RESEARCHER_MYSQL_ROOT_PASSWORD='123456'
export RESEARCHER_MYSQL_DATABASE='it_web_researcher'
export RESEARCHER_MYSQL_HOST_PORT='13306'
```

### 5.2 使用 `.env`

如果你希望每次都自动读取参数，可以创建：

```bash
cat > /opt/IT-Web/pythonBackend/Dockerfile/.env <<'EOF'
ZHIPU_API_KEY=你的模型 Key
ZHIPU_BASE_URL=https://api.deepseek.com/v1
ZHIPU_MODEL=deepseek-chat
DEVELOPER_AGENT_ENABLE_LLM=1
PYTHON_MAIN_HOST_PORT=18080
PYTHON_DEVELOPER_HOST_PORT=18081
RESEARCHER_MYSQL_ROOT_PASSWORD=123456
RESEARCHER_MYSQL_DATABASE=it_web_researcher
RESEARCHER_MYSQL_HOST_PORT=13306
EOF
```

如果你要覆盖连接串（一般不需要），可额外设置：

```bash
RESEARCHER_MYSQL_URL=mysql+pymysql://root:123456@researcher-mysql:3306/it_web_researcher?charset=utf8mb4
```

---

## 6. 启动方式

先给脚本执行权限：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
chmod +x rebuild_stack.sh
```

### 6.1 首次启动

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
./rebuild_stack.sh
```

首次启动后无需手动建库建表：`python-researcher-sync` 在启动命令里会自动执行 `database.py`。

### 6.2 拉取代码并重新构建启动

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
./rebuild_stack.sh --pull
```

### 6.3 只重建某一个服务

例如只重建主服务：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
./rebuild_stack.sh --service python-main
```

只重建 developer 服务：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
./rebuild_stack.sh --service python-developer
```

### 6.4 强制不使用缓存构建

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
./rebuild_stack.sh --build-no-cache
```

---

## 7. 是否清空向量数据库

默认情况下，脚本**不会**清空 `data/chromadb`。

如果你要让 Python 服务重新初始化向量库，可以执行：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
./rebuild_stack.sh --reset-vector-db
```

这个操作会清空：

- `pythonBackend/data/chromadb`

适合以下场景：

- 更新了知识库源文件
- 需要重新构建向量索引
- 旧数据冲突或损坏

> 注意：这不会删除代码仓库，也不会删除 Docker 镜像，只是清掉向量数据库目录。

---

## 8. Python 服务如何被 SpringBoot 通信使用

### 8.1 SpringBoot 直接访问 Python 的方式

你当前 SpringBoot 侧已经在使用这些配置项：

- `ai.python-service.url`
- `developer.python-service.enabled`
- `developer.python-service.url`

SpringBoot 代码会分别访问：

- `POST {ai.python-service.url}/chat`
- `POST {developer.python-service.url}/developer/knowledge/generate`
- `POST {developer.python-service.url}/developer/knowledge/evaluate-subjective`
- `POST {developer.python-service.url}/developer/knowledge/evaluate-code-fill`

### 8.2 如果 SpringBoot 在另一台服务器上

那就不要再写 `localhost`，而要写 Python 服务器的公网 IP 或域名。

例如：

```yaml
ai:
  python-service:
    url: http://<Python服务器IP>:18080

developer:
  python-service:
    enabled: true
    url: http://<Python服务器IP>:18081
```

如果你使用域名，也可以写成：

```yaml
ai:
  python-service:
    url: http://python-api.example.com:18080

developer:
  python-service:
    enabled: true
    url: http://python-api.example.com:18081
```

### 8.3 如果你想走反向代理

也可以在 Nginx 上配置统一入口，例如：

- `/chat` -> `http://127.0.0.1:18080/chat`
- `/developer/knowledge/*` -> `http://127.0.0.1:18081/developer/knowledge/*`

但无论是否反代，SpringBoot 最终都要能访问到 Python 的 HTTP 地址。

### 8.4 检查通信是否成功

在 SpringBoot 服务器上执行：

```bash
curl -I http://<Python服务器IP>:18081/health
```

再测试接口：

```bash
curl -X POST "http://<Python服务器IP>:18080/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "query": "你好",
    "history": [],
    "agent_name": "nova"
  }'
```

如果能收到 JSON 响应，说明 Python 服务可被 SpringBoot 正常调用。

---

## 9. 如何修改 SpringBoot 端配置

如果 SpringBoot 端是独立部署的，建议在其 `application.yml` 或环境变量中改成 Python 服务器地址。

示例：

```yaml
ai:
  python-service:
    url: http://<Python服务器IP>:18080

developer:
  python-service:
    enabled: true
    url: http://<Python服务器IP>:18081
```

**如果你使用的是 Docker 部署 SpringBoot，也可以把这两个值注入到 SpringBoot 容器的环境变量里。**

---

## 10. 查看运行状态与日志

### 10.1 查看容器状态

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml ps
```

### 10.2 查看主服务日志

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml logs -f python-main
```

### 10.3 查看 developer 服务日志

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml logs -f python-developer
```

### 10.4 查看健康检查

```bash
curl http://127.0.0.1:18081/health
```

检查本地 researcher MySQL：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml exec researcher-mysql mysql -uroot -p${RESEARCHER_MYSQL_ROOT_PASSWORD:-123456} -e "SHOW DATABASES;"
docker compose -f docker.yml exec researcher-mysql mysql -uroot -p${RESEARCHER_MYSQL_ROOT_PASSWORD:-123456} -e "USE ${RESEARCHER_MYSQL_DATABASE:-it_web_researcher}; SHOW TABLES;"
```

主服务当前没有单独的 `/health`，可直接用 `curl` 测试接口：

```bash
curl -X POST http://127.0.0.1:18080/chat \
  -H "Content-Type: application/json" \
  -d '{"query":"test","history":[],"agent_name":"nova"}'
```

---

## 11. 常用运维命令

停止：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml down
```

重启：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml restart
```

仅停某个服务：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml stop python-main
```

### 11.1 导入 developer-knowledge 到 ChromaDB（部署后）

先做一次 dry-run，确认能正常分块：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml exec python-developer \
  python developer/scripts/ingest_scoped_docs.py \
  --input /app/pythonBackend/data/markdowns \
  --recursive \
  --kb-scope developer \
  --dry-run
```

正式导入：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml exec python-developer \
  python developer/scripts/ingest_scoped_docs.py \
  --input /app/pythonBackend/data/markdowns \
  --recursive \
  --kb-scope developer
```

如果你的资源在 PDF 目录，也可以追加一次：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml exec python-developer \
  python developer/scripts/ingest_scoped_docs.py \
  --input /app/pythonBackend/data/pdfs \
  --recursive \
  --kb-scope developer
```

### 11.1.1 Python 端验收命令块（建议部署后立即执行）

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile

# 1) 容器状态
docker compose -f docker.yml ps

# 2) developer 健康检查
curl -i http://127.0.0.1:18081/health

# 3) main 接口连通性（按你的模型配置会返回业务 JSON 或错误详情）
curl -m 20 -X POST "http://127.0.0.1:18080/chat" \
  -H "Content-Type: application/json" \
  -d '{"query":"ping","history":[],"agent_name":"nova"}'

# 4) researcher 本地库与表是否存在
docker compose -f docker.yml exec researcher-mysql mysql -uroot -p${RESEARCHER_MYSQL_ROOT_PASSWORD:-123456} -e "SHOW DATABASES;"
docker compose -f docker.yml exec researcher-mysql mysql -uroot -p${RESEARCHER_MYSQL_ROOT_PASSWORD:-123456} -e "USE ${RESEARCHER_MYSQL_DATABASE:-it_web_researcher}; SHOW TABLES;"

# 5) researcher 自动任务日志（应看到 startup run + next run at 04:00）
docker compose -f docker.yml logs --tail=200 python-researcher-sync

# 6) developer-knowledge 检索联通性（可选）
docker compose -f docker.yml exec python-developer \
  python developer/scripts/test_knowledge_agent.py
```

### 11.1.2 按目录名作为 scope 批量导入（推荐）

如果你把知识目录组织成下面这种结构：

```text
/app/pythonBackend/data/markdowns/
  python/
  ml/
  dl/
```

可以直接运行批量导入脚本（目录名自动映射为 `kb_scope`）：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml exec python-developer \
  python developer/scripts/ingest_scope_dirs.py \
  --base /app/pythonBackend/data/markdowns \
  --recursive
```

先预览再正式写入：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml exec python-developer \
  python developer/scripts/ingest_scope_dirs.py \
  --base /app/pythonBackend/data/markdowns \
  --recursive \
  --dry-run
```

> 说明：可以做，但**不建议**在 Docker 镜像构建阶段 (`docker build`) 执行向量库导入。
> 原因是构建阶段通常拿不到运行时挂载的数据目录，而且向量库会被写进镜像层；当运行时再挂载 `data/chromadb` 卷后，构建阶段写入的数据可能被覆盖或不可见。
> 推荐做法是：容器启动后（或部署后）执行上述导入命令，必要时做成独立初始化脚本/一次性任务。

### 11.2 researcher_workspace 手动更新（新闻/榜单）

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml exec python-main python researcher_workspace/benchmark_scraper.py
docker compose -f docker.yml exec python-main python researcher_workspace/harvester.py
docker compose -f docker.yml exec python-main python researcher_workspace/news_harvester.py
```

### 11.3 researcher_workspace 自动更新（每日 04:00）

`python-researcher-sync` 会随 `docker compose up -d` 一起启动，流程如下：

1. 先执行 `database.py`（自动创建库/表，幂等）
2. 立即执行一次 researcher 同步任务
3. 按服务器时区每日定时执行（默认 `04:00`）

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml up -d python-researcher-sync
```

查看日志：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
docker compose -f docker.yml logs -f python-researcher-sync
```

默认按服务器时间 `04:00` 执行。可在 `.env` 设置：

```bash
TZ=Asia/Shanghai
RESEARCHER_DAILY_RUN_AT=04:00
RESEARCHER_MYSQL_URL=mysql+pymysql://root:123456@researcher-mysql:3306/it_web_researcher?charset=utf8mb4
```

> 说明：如果使用本地 `researcher-mysql`（Compose 内置 MySQL），通常不需要你手工先建数据库。
> `MYSQL_DATABASE` 会在 MySQL 首次初始化数据目录时创建数据库；`database.py` 会进一步执行 `CREATE DATABASE IF NOT EXISTS` + `create_all`，自动补齐数据库与表结构。

---

## 12. 如果拉取基础镜像时网络不稳定

构建 Python 镜像时需要拉取 `python:3.11-slim`。
如果你所在网络访问 Docker Hub 不稳定，可以：

1. 给 Docker 配置镜像加速源
2. 先在能联网的机器上构建后再导出镜像
3. 使用你自己的镜像仓库

如果你后面需要，我也可以再帮你补一份适合 Linux 服务器的镜像加速配置方案。

---

## 13. 推荐的上线流程

1. 把代码同步到服务器
2. 检查 `ZHIPU_API_KEY` 和端口变量
3. 执行 `./rebuild_stack.sh`
4. 用 `curl` 检查 `18081/health`
5. 在 SpringBoot 服务器里把 Python 地址改成 `http://<Python服务器IP>:18080` 和 `http://<Python服务器IP>:18081`
6. 重新启动 SpringBoot
7. 通过前端验证聊天、知识生成和主业务流程

---

## 14. 常见问题

### 14.1 SpringBoot 连接 Python 返回 403 或连接失败

通常是下面几个原因：

- SpringBoot 里还在用 `localhost`
- Python 服务端口未开放
- Python 服务没启动
- 反向代理配置错误
- 安全组/防火墙未放行 `18080/18081`

### 14.2 启动后接口返回空或异常

建议优先查看：

```bash
docker compose -f docker.yml logs -f python-main
docker compose -f docker.yml logs -f python-developer
```

### 14.3 我只想更新知识库，不想重建镜像

可以直接：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
./rebuild_stack.sh --no-pull
```

然后只清空向量库再启动：

```bash
cd /opt/IT-Web/pythonBackend/Dockerfile
./rebuild_stack.sh --no-pull --reset-vector-db
```

