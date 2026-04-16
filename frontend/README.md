# IT-Web 前端（Vue + Vite）

## 快速开始（本地）

```bash
cd frontend
npm install
npm run dev
```

本地默认访问地址：`http://localhost:3000`

## GitHub OAuth 配置

本项目在 `/login` 处理 GitHub 回调。

### 1) 在 GitHub 创建 OAuth App

进入 GitHub：`Settings -> Developer settings -> OAuth Apps -> New OAuth App`

- Application name：`Nekova`（或你自定义的名称）
- Homepage URL（本地）：`http://localhost:3000`
- Authorization callback URL（本地）：`http://localhost:3000/login`

创建后保存并记录：

- `Client ID`
- `Client Secret`

### 2) 前端 env（本地）

基于 `frontend/.env.example` 创建 `frontend/.env`：

```dotenv
VITE_GITHUB_CLIENT_ID=your_client_id
VITE_GITHUB_REDIRECT_URI=http://localhost:3000/login
```

### 3) 后端 env（本地）

后端会在 `backend/src/main/resources/application.yml` 中读取这些变量。
基于 `backend/.env.example` 创建 `backend/.env`（或在启动后端前设置系统环境变量）：

```dotenv
GITHUB_CLIENT_ID=your_client_id
GITHUB_CLIENT_SECRET=your_client_secret
```

### 4) 验证

- 打开 `http://localhost:3000/login`
- 点击 `以 GitHub 继续`
- 授权回调后，URL 应返回 `/login?code=...`，登录成功后会继续跳转

## Docker 部署说明

如果使用 Compose 部署，回调 URL 需要与前端映射端口一致，例如：

- `http://localhost:13000/login`

完整 Docker 步骤见 `Dockerfile/DEPLOY_LINUX_DOCKER_COMPOSE.md`。
