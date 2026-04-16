<template>
  <section class="manual-page">
    <div class="manual-container">
      <button type="button" class="back-btn" @click="goBack">← 返回</button>

      <header class="manual-hero">
        <h1>网站使用手册</h1>
        <p>快速了解 Nekova 的核心功能：从注册登录，到学习、开发、研究和 AI 助手联动，帮助你高效上手。</p>
      </header>

      <div class="manual-grid">
        <article class="manual-card">
          <h2>1. 登录与注册</h2>
          <p>你可以通过邮箱注册账号，或使用 GitHub 一键登录。首次登录建议完善昵称与头像，系统会根据身份展示对应 Dashboard。</p>
        </article>

        <article class="manual-card">
          <h2>2. 学习者如何使用</h2>
          <p>学习者可按课程阶段逐步推进，结合 AI 即时答疑和学习中心统计复盘学习节奏，形成稳定成长路径。</p>
        </article>

        <article class="manual-card">
          <h2>3. 开发者如何使用</h2>
          <p>开发者模块采用等级与技能树机制，结合项目流程任务推进能力升级；系统还会基于画像推送针对性训练题目。</p>
        </article>

        <article class="manual-card">
          <h2>4. 研究者如何使用</h2>
          <p>研究者模块聚焦前沿论文追踪、工作台拆解与复现实验，支持将阅读、推演、验证串联为可执行研究流程。</p>
        </article>

        <article class="manual-card manual-card--wide">
          <h2>5. AI 助手能力</h2>
          <p>AI 助手支持快速模式与专家模式，可结合页面上下文进行分析、生成建议、触发导航动作，并在需要时给出更深度的推理结果。</p>
        </article>
      </div>

      <section class="dev-section">
        <h2>开发者</h2>
        <p>感谢以下开发者对 Nekova 的设计与实现贡献。</p>
        <div class="dev-grid">
          <article v-for="(dev, index) in developers" :key="dev.name" class="dev-card" :class="{ 'is-last-row': index >= 3 }">
            <a :href="dev.github" target="_blank" rel="noopener noreferrer" class="avatar-link" :title="`访问 ${dev.name} 的 GitHub`">
              <img :src="dev.avatar" :alt="dev.name" class="dev-avatar" />
            </a>
            <a :href="dev.github" target="_blank" rel="noopener noreferrer" class="dev-name">{{ dev.name }}</a>
          </article>
        </div>
      </section>
    </div>
  </section>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

const goBack = () => {
  if (window.history.length > 1) {
    router.back()
    return
  }
  router.push('/')
}

const developers = [
  { name: 'Neka', github: 'https://github.com/Neka-Ev', avatar: 'https://avatars.githubusercontent.com/u/185333492?v=4' },
  { name: 'Nova', github: 'https://github.com/zyc720', avatar: 'https://avatars.githubusercontent.com/u/172453243?v=4' },
  { name: 'Bingchuanchuan', github: 'https://github.com/tianqi798', avatar: 'https://avatars.githubusercontent.com/u/172452934?v=4' },
  { name: 'Peggeyyy', github: 'https://github.com/Peggeyyy', avatar: 'https://avatars.githubusercontent.com/u/275887892?v=4' },
  { name: 'wangerw62-lgtm', github: 'https://github.com/wangerw62-lgtm', avatar: 'https://avatars.githubusercontent.com/u/275868023?v=4' }
]
</script>

<style scoped>
.manual-page {
  min-height: calc(100vh - 110px);
  padding: 90px 24px 40px;
  background: linear-gradient(180deg, #f8fbff 0%, #eef4ff 40%, #ffffff 100%);
}

.manual-container {
  max-width: 1180px;
  margin: 0 auto;
}

.back-btn {
  border: none;
  background: transparent;
  color: #1d4ed8;
  font-size: 14px;
  font-weight: 700;
  cursor: pointer;
  margin-bottom: 18px;
}

.manual-hero {
  border: 1px solid #d9e7ff;
  border-radius: 16px;
  padding: 18px 20px;
  background: rgba(255, 255, 255, 0.9);
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.08);
}

.manual-hero h1 {
  margin: 0;
  font-size: 28px;
  color: #15345e;
}

.manual-hero p {
  margin: 10px 0 0;
  color: #4c6788;
  line-height: 1.7;
}

.manual-grid {
  margin-top: 18px;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.manual-card {
  border: 1px solid #dbe8fb;
  border-radius: 14px;
  padding: 16px;
  background: #ffffff;
}

.manual-card--wide {
  grid-column: span 2;
}

.manual-card h2 {
  margin: 0;
  font-size: 18px;
  color: #1e3557;
}

.manual-card p {
  margin: 10px 0 0;
  color: #5a7190;
  line-height: 1.7;
}

.dev-section {
  margin-top: 22px;
  border: 1px solid #dbe8fb;
  border-radius: 14px;
  padding: 16px;
  background: #ffffff;
}

.dev-section h2 {
  margin: 0;
  color: #173b66;
}

.dev-section p {
  margin: 8px 0 14px;
  color: #5a7190;
}

.dev-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
}

.dev-card {
  grid-column: span 2;
  display: flex;
  flex-direction: column;
  align-items: center;
  border: 1px solid #e1ebfb;
  border-radius: 12px;
  padding: 12px 8px;
  background: #f9fbff;
}

.dev-card.is-last-row:nth-child(4) {
  grid-column: 2 / span 2;
}

.dev-card.is-last-row:nth-child(5) {
  grid-column: 4 / span 2;
}

.avatar-link {
  display: inline-flex;
}

.dev-avatar {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid #d7e4fb;
}

.dev-name {
  margin-top: 8px;
  text-decoration: none;
  color: #1d4ed8;
  font-weight: 700;
}

.dev-name:hover {
  text-decoration: underline;
}

@media (max-width: 768px) {
  .manual-grid {
    grid-template-columns: 1fr;
  }

  .manual-card--wide {
    grid-column: span 1;
  }

  .dev-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .dev-card,
  .dev-card.is-last-row:nth-child(4),
  .dev-card.is-last-row:nth-child(5) {
    grid-column: span 1;
  }
}
</style>


