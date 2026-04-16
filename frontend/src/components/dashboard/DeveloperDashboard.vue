<template>
  <transition name="dashboard-fade" appear>
    <section class="relative isolate min-h-[calc(100vh-220px)] px-1 pb-6 pt-14 text-slate-800 dark:text-slate-100 md:px-2 md:pt-16">
      
      <!-- ================= 1. 顶部欢迎横幅 ================= -->
      <div class="welcome-canvas">
        <img src="/src/assets/icons/openclaw-dark.svg" alt="NovaClaw" class="canvas-mascot" />
        <div class="canvas-text">
          <h1 class="title">你好！我是 NekaClaw，<br>开启你的 AI 人工智能之旅</h1>
          <p class="subtitle">有任何问题都可以点击Hiyori唤醒我</p>
        </div>
      </div>

      <div class="dashboard-content">
        <div class="relative z-10 space-y-6">
          <UserStats
            :user="dashboardState.user"
            :xp-percent="xpPercent"
            :skill-scores="dashboardState.user.skills"
            :completed-project-count="completedProjectCount"
          />
          <div class="grid gap-6 xl:grid-cols-[minmax(0,1.7fr)_minmax(0,1fr)]">
            <SkillTree
              :nodes="dashboardState.skillNodes"
              :edges="dashboardState.skillEdges"
              :user-profile="dashboardState.user.skills"
              :selected-node-id="dashboardState.selectedSkillId"
              @select-node="selectSkill"
              @close-detail="dashboardState.selectedSkillId = ''"
              @open-project="openProject"
            />
            <ProjectPanel :projects="dashboardState.projects" />
          </div>
        </div>

        <!-- ================= 2. 学习社区 (特性展示风格) ================= -->
        <section class="community-section">
          <div class="community-feature-block">
            <!-- 图标 -->
            <div class="feature-icon">
              <svg viewBox="0 0 24 24" width="56" height="56" stroke="currentColor" stroke-width="1.5" fill="none" stroke-linecap="round" stroke-linejoin="round">
                <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path>
                <circle cx="9" cy="7" r="4"></circle>
                <path d="M23 21v-2a4 4 0 0 0-3-3.87"></path>
                <path d="M16 3.13a4 4 0 0 1 0 7.75"></path>
              </svg>
            </div>
            <!-- 标题 -->
            <h3 class="feature-title">AI 炼丹社区</h3>
            <!-- 介绍描述 -->
            <p class="feature-desc">
              加入我们的圈子，与志同道合的开发者一起交流模型、分享经验、答疑解惑。
            </p>
            <!-- 纯文本蓝色入口 -->
            <router-link to="/forum" class="text-link-enter">
              加入社区 &rarr;
            </router-link>
          </div>
        </section>
      </div>
    </section>
  </transition>
</template>

<script setup>
import { computed, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import UserStats from '../developer-section/developer-dashboard/UserStats.vue'
import SkillTree from '../developer-section/developer-dashboard/SkillTree.vue'
import ProjectPanel from '../developer-section/developer-dashboard/ProjectPanel.vue'
import { getDeveloperDashboardData } from '../../services/developerDashboardService'

const router = useRouter()

const dashboardState = reactive({
  user: {
    id: null,
    title: 'AI Developer',
    level: 1,
    xp: 0,
    nextLevelXp: 100,
    skills: {
      coding: 0,
      ai: 0,
      system: 0,
      theory: 0,
    },
  },
  selectedSkillId: '',
  skillNodes: [],
  skillEdges: [],
  projects: [],
})

const initializeDashboard = async () => {
  const payload = await getDeveloperDashboardData()
  if (!payload) {
    return
  }
  Object.assign(dashboardState, payload)
}

onMounted(() => {
  initializeDashboard()
})

const xpPercent = computed(() => {
  const { xp, nextLevelXp } = dashboardState.user
  if (!nextLevelXp) {
    return 0
  }
  return Math.min(100, Math.round((xp / nextLevelXp) * 100))
})

const completedProjectCount = computed(
  () => (dashboardState.projects || []).filter((project) => project.status === 'completed').length,
)

const selectSkill = (id) => {
  dashboardState.selectedSkillId = id
}

const openProject = (skillId) => {
  router.push({
    name: 'ProjectPlayground',
    params: { id: skillId },
  })
}
</script>

<style scoped>
.dashboard-fade-enter-active,
.dashboard-fade-leave-active {
  transition: opacity 0.45s ease, transform 0.45s ease;
}

.dashboard-fade-enter-from,
.dashboard-fade-leave-to {
  opacity: 0;
  transform: translateY(12px);
}

/* ================= 欢迎横幅 ================= */
.welcome-canvas {
  width: 100%;
  padding-top: 60px;
  padding-bottom: 50px;
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 32px;
}

.canvas-mascot {
  width: 120px;
  height: 120px;
  opacity: 0.95;
}

.canvas-text {
  display: flex;
  flex-direction: column;
  gap: 8px;
  text-align: left;
}

.title {
  font-size: 1.8rem;
  font-weight: 800;
  color: #1e293b;
  line-height: 1.3;
  margin: 0;
}

.subtitle {
  font-size: 1rem;
  color: #64748b;
  margin: 0;
  line-height: 1.6;
}

/* ================= 核心内容区约束 ================= */
.dashboard-content {
  width: 100%;
  max-width: 1200px;
  display: flex;
  flex-direction: column;
  gap: 100px;
  padding: 0 32px;
  box-sizing: border-box;
  margin: 0 auto;
}

/* ================= 学习社区 (特性展示风格) ================= */
.community-section {
  width: 100%;
  display: flex;
  justify-content: center;
  padding: 40px 0 80px 0;
}

.community-feature-block {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  max-width: 500px;
}

.feature-icon {
  margin-bottom: 24px;
  color: #1e293b;
}

.feature-title {
  font-size: 1.5rem;
  font-weight: 700;
  color: #1e293b;
  margin: 0 0 16px 0;
}

.feature-desc {
  font-size: 1.05rem;
  color: #64748b;
  line-height: 1.6;
  margin: 0 0 24px 0;
}

/* 纯蓝字入口链接 */
.text-link-enter {
  font-size: 1.1rem;
  font-weight: 600;
  color: #4285f4;
  text-decoration: none;
  transition: all 0.2s ease;
  padding: 8px 16px;
}

.text-link-enter:hover {
  color: #3367d6;
  text-decoration: underline;
}

/* ================= 响应式 ================= */
@media (max-width: 768px) {
  .welcome-canvas {
    flex-direction: column;
    text-align: center;
  }
  
  .canvas-text {
    text-align: center;
  }
  
  .dashboard-content {
    padding: 0 16px;
  }
}
</style>