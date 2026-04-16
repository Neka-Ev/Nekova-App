# it-web Linux 终端部署指南 (Docker Compose)

本指南使用 `Dockerfile/docker.yml` 通过终端部署项目的 **Spring Boot + Vue3 + MySQL**，不依赖宝塔可视化启动。

当前 `docker.yml` 的数据库实际名称为 `it_web_db`（下文“it-web-db”均指该库）。

## 1) 前提条件

- Linux 服务器已安装 Docker Engine 与 Docker Compose 插件
- 服务器已安装 Git
- 建议开放端口：`22`（SSH）、`80/443`（站点访问）

说明：Compose 中端口默认绑定 `127.0.0.1`：`13306`、`18080`、`13000`，更安全且避免端口冲突。

## 2) 拉取代码到服务器

示例路径：`/opt/it-web`

```bash
cd /opt
git clone <你的仓库地址> it-web
cd /opt/it-web
git pull
```

请确认文件存在：

- `/opt/it-web/backend/it_web_db.sql`
- `/opt/it-web/Dockerfile/docker.yml`

## 3) 终端配置环境变量

```bash
cd /opt/it-web/Dockerfile
export MYSQL_ROOT_PASSWORD='请改成强密码'
export MYSQL_HOST_PORT='13306'
export BACKEND_HOST_PORT='18080'
export FRONTEND_HOST_PORT='13000'
```

可选（仅后端需调用外部 Python 服务时）：

```bash
export AI_PYTHON_SERVICE_URL='http://你的-python主机:8000'
export DEVELOPER_PYTHON_SERVICE_ENABLED='true'
export DEVELOPER_PYTHON_SERVICE_URL='http://你的-python主机:8001'
```

## 4) 拉取镜像并启动

```bash
cd /opt/it-web/Dockerfile
docker compose -f docker.yml pull
docker compose -f docker.yml up -d
```

## 5) 使用新 SQL 重建 it_web_db

> 关键点：MySQL 初始化 SQL 仅在 `mysql_data` 数据卷首次创建时执行。若要让新 SQL 生效，必须删除旧数据卷并重建。

### 5.1 替换为新 SQL

将你的新建库/建表脚本覆盖到：

- `/opt/it-web/backend/it_web_db.sql`

### 5.2 可选：先备份旧库

```bash
cd /opt/it-web/Dockerfile
docker compose -f docker.yml exec -T mysql \
  mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --databases it_web_db > /opt/it_web_db_backup_$(date +%F_%H%M%S).sql
```

### 5.3 强制重建数据库

```bash
cd /opt/it-web/Dockerfile
docker compose -f docker.yml down -v
docker compose -f docker.yml up -d mysql
docker compose -f docker.yml logs -f mysql
```

看到 MySQL 初始化完成后，再启动全栈：

```bash
docker compose -f docker.yml up -d backend frontend
```

## 6) 验证新库是否生效

```bash
cd /opt/it-web/Dockerfile
docker compose -f docker.yml ps
docker compose -f docker.yml exec mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "SHOW DATABASES;"
docker compose -f docker.yml exec mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -D it_web_db -e "SHOW TABLES;"
docker compose -f docker.yml logs --tail=200 backend
docker compose -f docker.yml logs --tail=200 frontend
```

本机访问验证：

- 前端：`http://127.0.0.1:13000`
- 后端：`http://127.0.0.1:18080`

## 7) 常用运维命令

```bash
cd /opt/it-web/Dockerfile
docker compose -f docker.yml restart
docker compose -f docker.yml stop
docker compose -f docker.yml start
docker compose -f docker.yml down
docker compose -f docker.yml down -v
docker compose -f docker.yml logs -f backend
docker compose -f docker.yml logs -f mysql
docker compose -f docker.yml logs -f frontend
```

## 8) 一键拉取 + 重建 + 启动脚本

本目录提供：`rebuild_stack.sh`

首次使用请赋予执行权限：

```bash
cd /opt/it-web/Dockerfile
chmod +x rebuild_stack.sh
```

默认执行（会 `git pull`、`compose pull`、停止服务并清理 `mysql_data` + `maven_cache` 后重建启动）：

```bash
cd /opt/it-web/Dockerfile
./rebuild_stack.sh
```

非交互模式（自动确认删卷）：

```bash
cd /opt/it-web/Dockerfile
./rebuild_stack.sh -y
```

仅更新并重启，不清理任何卷：

```bash
cd /opt/it-web/Dockerfile
./rebuild_stack.sh --no-reset-db
```

只清理数据库卷（保留 Maven 缓存）：

```bash
cd /opt/it-web/Dockerfile
./rebuild_stack.sh --reset-db-only
```

只清理 Maven 缓存（保留数据库数据）：

```bash
cd /opt/it-web/Dockerfile
./rebuild_stack.sh --reset-maven-only
```

重建数据库但保留 Maven 缓存（等价写法）：

```bash
cd /opt/it-web/Dockerfile
./rebuild_stack.sh --no-reset-maven
```

跳过镜像拉取（本地镜像已最新时）：

```bash
cd /opt/it-web/Dockerfile
./rebuild_stack.sh --no-pull
```

## 9) 写入 .env 持久化配置

如果不想每次 `export`，可在 `Dockerfile` 目录创建 `.env`：

```bash
cat > /opt/it-web/Dockerfile/.env <<'EOF'
MYSQL_ROOT_PASSWORD=123456      
MYSQL_HOST_PORT=13306
BACKEND_HOST_PORT=18080
FRONTEND_HOST_PORT=13000
GITHUB_CLIENT_ID=Ov23li29EOUP2s54GswU
GITHUB_CLIENT_SECRET=2ed40bbc12782ddbd45a2b2a1b295a2e6b4a6077
VITE_GITHUB_CLIENT_ID=Ov23li29EOUP2s54GswU
VITE_GITHUB_REDIRECT_URI=http://114.116.255.70:13000/login
VITE_MEDIA_ORIGIN=http://114.116.255.70
VITE_WS_ORIGIN=ws://114.116.255.70
AI_PYTHON_SERVICE_URL=http://49.232.197.216:18080
DEVELOPER_PYTHON_SERVICE_ENABLED=true
DEVELOPER_PYTHON_SERVICE_URL=http://49.232.197.216:18081
EOF
```

创建后可直接启动：

```bash
cd /opt/it-web/Dockerfile
docker compose -f docker.yml up -d
```

## 10) GitHub OAuth 配置要点（本地与 Docker）

- 本地开发（Vite 默认 3000）：回调建议 `http://localhost:3000/login`
- Docker Compose（本指南默认映射 13000）：回调建议 `http://localhost:13000/login`
- GitHub OAuth App 里的回调地址必须与你当前访问入口一致，否则会在授权后失败
- 后端需要 `GITHUB_CLIENT_ID`、`GITHUB_CLIENT_SECRET`
- 前端需要 `VITE_GITHUB_CLIENT_ID`，并建议显式设置 `VITE_GITHUB_REDIRECT_URI`

如果你修改了端口映射（例如 `FRONTEND_HOST_PORT`），请同步更新 GitHub OAuth App 的 `Authorization callback URL`。

