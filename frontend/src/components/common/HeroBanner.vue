<!-- src/components/HeroBanner.vue -->
<template>
  <div class="hero-wrapper">
    <div class="hero-inner">

      <!-- ================= 左侧内容区 ================= -->
      <div class="hero-left">
        <div class="brand-banner">
          <img :src="logoRow" alt="Nekova" class="brand-logo-row" />
        </div>
        <h1 class="hero-title">每一次学习都更有深度！</h1>
        <p class="hero-subtitle">
          通过<strong>探索基础理论</strong>、<strong>系统认知项目</strong>与<strong>深度研究思考</strong>，以人工智能支持每位程序员都可以“深度学习”。
        </p>
      </div>
 
      <!-- ================= 中间插画区 ================= -->
      <div class="hero-collage">
        <!-- 手绘涂鸦装饰 -->
        <svg class="doodle-star" width="36" height="36" viewBox="0 0 24 24" fill="none" stroke="#f4a01c" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <line x1="12" y1="2" x2="12" y2="22"></line>
          <line x1="2" y1="12" x2="22" y2="12"></line>
          <line x1="5" y1="5" x2="19" y2="19"></line>
          <line x1="5" y1="19" x2="19" y2="5"></line>
        </svg>
        <div class="doodle-square"></div>

        <!-- 绿色背景块 -->
         <div class="shape bg-green-shape">
          <svg class="scribble-texture" width="100%" height="100%" xmlns="http://www.w3.org/2000/svg">
            <path d="M10,20 Q30,10 50,30 T90,20" stroke="rgba(255,255,255,0.3)" stroke-width="3" fill="none"/>
            <path d="M10,40 Q40,30 60,50 T120,40" stroke="rgba(255,255,255,0.3)" stroke-width="3" fill="none"/>
            <path d="M10,60 Q30,70 70,50 T150,60" stroke="rgba(255,255,255,0.3)" stroke-width="3" fill="none"/>
          </svg>
        </div>

        <div class="shape pic-1">
          <img src="/src/assets/icons/chatgpt.svg" width="52" height="52" />
        </div>
        <div class="shape pic-2">
          <img src="/src/assets/icons/gemini.svg" width="52" height="52" />
        </div>
        <div class="shape pic-3">
          <img src="/src/assets/icons/github.svg" width="52" height="52" />
        </div>
                <!-- 波浪线涂鸦 -->
        <svg class="doodle-squiggles" width="160" height="36" viewBox="0 0 180 40" fill="none" stroke="#000000" stroke-width="3">
          <path d="M5,20 C15,-10 35,-10 45,20 C55,50 75,50 85,20 C95,-10 115,-10 125,20 C135,50 155,50 165,20"></path>
        </svg>
      </div>

      <!-- ================= 右侧内容区 ================= -->
      <div class="hero-right">
            <h2 class="right-title">选择您的角色，注册学习吧！</h2>

            <div class="role-buttons">
            <button class="role-btn" @click="goToRegister('learner')">
                我是初学者
                <svg viewBox="0 0 24 24" width="18" height="18" stroke="currentColor" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"><polyline points="9 18 15 12 9 6"></polyline></svg>
            </button>
            <button class="role-btn" @click="goToRegister('developer')">
                我是开发者
                <svg viewBox="0 0 24 24" width="18" height="18" stroke="currentColor" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"><polyline points="9 18 15 12 9 6"></polyline></svg>
            </button>
            <button class="role-btn" @click="goToRegister('researcher')">
                我是研究员
                <svg viewBox="0 0 24 24" width="18" height="18" stroke="currentColor" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"><polyline points="9 18 15 12 9 6"></polyline></svg>
            </button>
            </div>

            <div class="login-hint">
            已经有一个 Nekova 账号了？ <router-link to="/login" class="login-link">登录</router-link>
            </div>
      </div>

    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import logoRow from '../../assets/icons/logo/logo-row.png'

const router = useRouter()

const goToRegister = (role) => {
  router.push({ path: '/register', query: { role } })
}
</script>

<style scoped>
/* 最外层：直接融入页面背景，无包裹感 */
.hero-wrapper {
  width: 100%;
  background-color: transparent; /* 完全透明，融入父级背景 */
  padding: 48px 0 40px 0;        /* 高度压低：上下 padding 收紧 */
}

/* 内层三栏布局：左文字 + 中插画 + 右表单 */
.hero-inner {
  max-width: 1400px;
  margin: 0 auto;
  padding: 15px 60px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 26px;
}

/* ================= 左侧文字区 ================= */
.hero-left {
  flex: 1.2;
  max-width: 425px;
}

.brand-banner {
  position: relative;
  width: fit-content;
  margin-bottom: 14px;
  border-radius: 12px;
  overflow: hidden;
  filter: drop-shadow(0 0 10px rgba(24, 101, 242, 0.18));
}

.brand-logo-row {
  display: block;
  width: min(300px, 100%);
  height: auto;
}

.hero-title {
  font-family: Georgia, "Times New Roman", serif;
  font-size: 2.4rem;          /* 字号略收 */
  color: #21242c;
  margin: 0 0 14px 0;
  font-weight: 700;
  line-height: 1.2;
  letter-spacing: -0.5px;
}


.hero-subtitle {
  font-size: 1rem;
  color: #4a4f5a;
  line-height: 1.65;
  margin: 0;
  max-width: 420px;
}

/* ================= 中间插画区 ================= */
.hero-collage {
  flex: 0 0 280px;             /* 固定宽度，不拉伸 */
  position: relative;
  height: 220px;               /* 高度压低 */
}

.doodle-star {
  position: absolute;
  top: 6px; right: 60px;
  z-index: 5;
}

.doodle-square {
  position: absolute;
  top: 18px; right: 28px;
  width: 12px; height: 12px;
  border: 2px solid #e55c3c;
  transform: rotate(15deg);
  z-index: 5;
}

.doodle-squiggles {
  position: absolute;
  bottom: 0; left: 50px;
  z-index: 6;
}

/* 基础形状 */
.shape {
  position: absolute;
  overflow: hidden;
  display: flex;
  justify-content: center;
  align-items: center;
  box-shadow: 0 8px 24px rgba(0,0,0,0.1);
  background-color: #f0f0f0;
}
.shape .emoji { font-size: 3rem; }

/* 绿色背景块 */
.bg-green-shape {
  width: 190px; height: 190px;
  background-color: #55916f;
  border-radius: 40px 80px 50px 60px;
  top: 8px; left: 10px;
  z-index: 1;
  box-shadow: none;
}
.scribble-texture { opacity: 0.5; }

/* 左下角圆形 */
.pic-1 {
  width: 110px; height: 110px;
  border-radius: 50%;
  background: linear-gradient(135deg, #ff9a9e 0%, #fecfef 100%);
  bottom: 10px; left: 0;
  z-index: 3;
}

/* 中间多边形 */
.pic-2 {
  width: 130px; height: 130px;
  clip-path: polygon(20% 0%, 100% 10%, 90% 100%, 0% 90%);
  background: linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%);
  top: 0; left: 100px;
  z-index: 2;
  border-radius: 10px;
}

/* 右下角矩形 */
.pic-3 {
  width: 120px; height: 100px;
  border-radius: 8px;
  background: linear-gradient(135deg, #f6d365 0%, #fda085 100%);
  bottom: 16px; right: 10px;
  z-index: 4;
  transform: rotate(5deg);
}

/* ================= 右侧表单区 ================= */
.hero-right {
  flex: 1;
  max-width: 400px;
}

.right-title {
  font-size: 1.25rem;
  color: #21242c;
  margin: 0 0 16px 0;
  font-weight: 700;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
}

.role-buttons {
  display: flex;
  flex-direction: column;
  gap: 10px;                  /* 按钮间距收紧 */
  margin-bottom: 16px;
}

.role-btn {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  padding: 16px 20px;         /* 按钮高度压低 */
  background-color: #f2f7ff;
  border: 1px solid #dce8ff;
  border-radius: 4px;
  color: #1865f2;
  font-size: 1rem;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.2s ease;
  font-family: inherit;
}

.role-btn:hover {
  background-color: #e5f0ff;
  border-color: #b5ceff;
  box-shadow: 0 2px 8px rgba(24, 101, 242, 0.08);
}

.login-hint {
  font-size: 0.95rem;
  color: #4a4f5a;
  margin-top: 16px;
}
.login-link {
  color: #1865f2;
  font-weight: 600;
  text-decoration: none;
}

/* User Profile Styles */
.user-profile {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 16px;
    padding: 24px;
    background: white;
    border-radius: 12px;
    box-shadow: 0 4px 12px rgba(0,0,0,0.05);
}

.avatar {
    width: 80px;
    height: 80px;
    border-radius: 50%;
    object-fit: cover;
    border: 3px solid #f2f7ff;
}

.user-info {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
}

.name-row {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 1.25rem;
    font-weight: 700;
    color: #21242c;
}

.nickname.github-user {
    color: #2da44e; /* GitHub Green */
}

.github-icon-small {
    width: 20px;
    height: 20px;
}

.email {
    font-size: 0.9rem;
    color: #666;
}

.role-badge {
    margin-top: 8px;
    padding: 4px 12px;
    border-radius: 20px;
    font-size: 0.85rem;
    font-weight: 600;
    text-transform: uppercase;
}

.role-badge.learner {
    background-color: #e3f2fd;
    color: #1976d2;
}

.role-badge.developer {
    background-color: #e8f5e9;
    color: #2e7d32;
}

.role-badge.researcher {
    background-color: #f3e5f5;
    color: #7b1fa2;
}

.logout-btn {
    margin-top: 16px;
    padding: 8px 16px;
    border: 1px solid #ddd;
    background: transparent;
    border-radius: 6px;
    cursor: pointer;
    color: #666;
    font-size: 0.9rem;
    transition: all 0.2s;
}
.logout-btn:hover {
    background: #f5f5f5;
    color: #333;
}

/* ================= 响应式 ================= */
@media (max-width: 1024px) {
  .hero-inner {
    flex-wrap: wrap;
    gap: 32px;
  }
  .hero-left {
    flex: 1 1 100%;
    max-width: 100%;
  }
  .hero-collage {
    flex: 0 0 240px;
  }
  .hero-right {
    flex: 1 1 300px;
  }
}

@media (max-width: 640px) {
  .hero-inner {
    flex-direction: column;
    padding: 0 24px;
  }
  .hero-collage {
    width: 100%;
    flex: 0 0 200px;
  }
  .hero-right {
    width: 100%;
  }
}
</style>