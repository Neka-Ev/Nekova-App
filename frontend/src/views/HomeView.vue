<template>
  <div class="home-container">
    
    <div v-if="!isLoggedIn" class="public-view">
      <HeroBanner />
      <WhyChooseUs />
      <TypewriterSection /> 
      <LearningCommunitySection />
      <ResourceNav />
    </div>
    <div v-else class="dashboard-view">
      <LearnerDashboard v-if="userRole === 'LEARNER'" />
      <DeveloperDashboard v-else-if="userRole === 'DEVELOPER'" />
      <ResearcherDashboard v-else-if="userRole === 'RESEARCHER'" />
      <ResourceNav v-else />
    </div>

    <transition name="github-role-fade">
      <div v-if="showGithubRolePanel" class="github-role-overlay" @click.self="closeRolePanel">
        <div class="github-role-panel">
          <div class="github-role-panel__header">
            <div>
              <p class="panel-eyebrow">{{ rolePanelEyebrow }}</p>
              <h3>{{ rolePanelTitle }}</h3>
              <p class="panel-desc">{{ rolePanelDescription }}</p>
            </div>
            <button type="button" class="panel-close" @click="closeRolePanel">×</button>
          </div>

          <div class="role-grid">
            <button
              v-for="role in rolePanelOptions"
              :key="role.value"
              type="button"
              class="role-card"
              :class="{ 'is-active': selectedGithubRole === role.value }"
              @click="selectedGithubRole = role.value"
            >
              <span class="role-card__title">{{ role.label }}</span>
              <span class="role-card__desc">{{ role.description }}</span>
            </button>
          </div>

          <div class="github-role-panel__actions">
            <button type="button" class="secondary-btn" @click="closeRolePanel">{{ rolePanelCancelText }}</button>
            <button type="button" class="primary-btn" @click="confirmRoleSelection">{{ rolePanelConfirmText }}</button>
          </div>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import HeroBanner from '../components/common/HeroBanner.vue'
import WhyChooseUs from '../components/common/WhyChooseUs.vue'
import ResourceNav from '../components/common/ResourceNav.vue'
import LearnerDashboard from '../components/dashboard/LearnerDashboard.vue'
import DeveloperDashboard from '../components/dashboard/DeveloperDashboard.vue'
import ResearcherDashboard from '../components/dashboard/ResearcherDashboard.vue'
import TypewriterSection from '../components/common/TypewriterSection.vue' 
import LearningCommunitySection from '../components/common/LearningCommunitySection.vue'
// 状态定义
const isLoggedIn = ref(false)
const userRole = ref('')
const currentUser = ref(null)
const showGithubRolePanel = ref(false)
const selectedGithubRole = ref('LEARNER')
const rolePanelMode = ref('github')
const route = useRoute()
const router = useRouter()
const GITHUB_ROLE_PENDING_KEY = 'github_role_pending'

const githubRoles = [
  {
    value: 'LEARNER',
    label: '学习者',
    description: '适合继续积累知识、浏览学习中心与社区内容。'
  },
  {
    value: 'DEVELOPER',
    label: '开发者',
    description: '适合进入开发者工作台、项目与技能成长路线。'
  },
  {
    value: 'RESEARCHER',
    label: '研究者',
    description: '适合侧重资料整理、研究视角与深度探索。'
  }
]

const rolePanelEyebrow = computed(() => rolePanelMode.value === 'switch' ? '切换身份' : 'GitHub 首次登录')
const rolePanelTitle = computed(() => rolePanelMode.value === 'switch' ? '请选择要切换到的身份' : '请选择你的身份')
const rolePanelDescription = computed(() => rolePanelMode.value === 'switch' ? '切换身份，继续探索本网站！' : '选择困难？没关系，成为学习者，内部还能切换！')
const rolePanelConfirmText = computed(() => rolePanelMode.value === 'switch' ? '确认切换' : '确认身份')
const rolePanelCancelText = computed(() => rolePanelMode.value === 'switch' ? '暂不切换，保持原身份' : '稍后再说，先用学习者')
const rolePanelOptions = computed(() => {
  const currentRole = currentUser.value?.role?.toUpperCase() || 'LEARNER'
  return rolePanelMode.value === 'switch'
    ? githubRoles.filter((role) => role.value !== currentRole)
    : githubRoles
})


const checkStatus = () => {
  const userData = localStorage.getItem('user')
  if (userData) {
    try {
      const user = JSON.parse(userData)
      currentUser.value = user
      isLoggedIn.value = true
      userRole.value = user.role?.toUpperCase() || ''
    } catch (e) {
      console.error('解析用户信息失败', e)
      handleUserLogout()
    }
  } else {
      handleUserLogout()
  }
}

const handleUserLogout = () => {
  isLoggedIn.value = false
  userRole.value = ''
  currentUser.value = null
  showGithubRolePanel.value = false
}

const getCurrentRole = () => currentUser.value?.role?.toUpperCase() || 'LEARNER'

const resolveDefaultSelectedRole = (mode) => {
  const currentRole = getCurrentRole()
  if (mode === 'switch') {
    const nextRole = githubRoles.find((role) => role.value !== currentRole)
    return nextRole?.value || currentRole
  }
  return currentRole || 'LEARNER'
}

const openRolePanel = (mode) => {
  rolePanelMode.value = mode
  selectedGithubRole.value = resolveDefaultSelectedRole(mode)
  showGithubRolePanel.value = true
}

const syncRoleSelectionPanel = () => {
  if (!isLoggedIn.value) {
    showGithubRolePanel.value = false
    return
  }

  const normalizeQueryFlag = (value) => {
    if (Array.isArray(value)) {
      return normalizeQueryFlag(value[0])
    }
    return value === '1' || value === 'true' || value === 1 || value === true
  }

  const hasPendingGithubRoleFlag = normalizeQueryFlag(route.query.github_role_pending)
    || sessionStorage.getItem(GITHUB_ROLE_PENDING_KEY) === '1'

  if (normalizeQueryFlag(route.query.switch_identity)) {
    openRolePanel('switch')
    return
  }

  if (hasPendingGithubRoleFlag) {
    sessionStorage.removeItem(GITHUB_ROLE_PENDING_KEY)
    openRolePanel('github')
    return
  }

  showGithubRolePanel.value = false
}

const getCurrentUser = () => {
  try {
    const raw = localStorage.getItem('user')
    return raw ? JSON.parse(raw) : null
  } catch (error) {
    return null
  }
}

const closeRolePanel = () => {
  showGithubRolePanel.value = false
  sessionStorage.removeItem(GITHUB_ROLE_PENDING_KEY)
  router.replace({ path: '/' })
}

const confirmRoleSelection = async () => {
  const currentUser = getCurrentUser()
  if (!currentUser?.id) {
    closeRolePanel()
    return
  }

  try {
    const response = await fetch(`/api/users/${currentUser.id}/role`, {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        'X-User-Id': String(currentUser.id)
      },
      body: JSON.stringify({ role: selectedGithubRole.value })
    })

    if (!response.ok) {
      throw new Error('role update failed')
    }

    const updatedUser = await response.json()
    localStorage.setItem('user', JSON.stringify(updatedUser))
    currentUser.value = updatedUser
    window.dispatchEvent(new Event('user-updated'))
    userRole.value = updatedUser.role?.toUpperCase() || selectedGithubRole.value
    showGithubRolePanel.value = false
    sessionStorage.removeItem(GITHUB_ROLE_PENDING_KEY)
    router.replace({ path: '/' })
  } catch (error) {
    console.error('更新 GitHub 身份失败', error)
    showGithubRolePanel.value = false
    sessionStorage.removeItem(GITHUB_ROLE_PENDING_KEY)
    router.replace({ path: '/' })
  }
}

// 组件挂载时检查
onMounted(() => {
  checkStatus()
  window.addEventListener('user-logged-out', handleUserLogout)
  window.addEventListener('user-updated', checkStatus)
  syncRoleSelectionPanel()
})

watch(
  () => [route.query.github_role_pending, route.query.switch_identity],
  () => {
    syncRoleSelectionPanel()
  }
)

onUnmounted(() => {
  window.removeEventListener('user-logged-out', handleUserLogout)
  window.removeEventListener('user-updated', checkStatus)
})
</script>

<style scoped>
.home-container {
  width: 100%;
}

.public-view {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.dashboard-view {
  width: 100%;
  max-width: 1400px; 
  margin: 0 auto;
  padding: 0 32px;
  box-sizing: border-box;
}

.github-role-overlay {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.38);
  backdrop-filter: blur(4px);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 2200;
}

.github-role-panel {
  width: min(720px, calc(100vw - 32px));
  background: #ffffff;
  border-radius: 24px;
  padding: 28px;
  box-shadow: 0 24px 80px rgba(15, 23, 42, 0.18);
  border: 1px solid rgba(226, 232, 240, 0.9);
}

.github-role-panel__header {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
  margin-bottom: 22px;
}

.panel-eyebrow {
  margin: 0 0 8px;
  color: #1865f2;
  font-size: 0.85rem;
  font-weight: 700;
  letter-spacing: 0.04em;
}

.github-role-panel h3 {
  margin: 0;
  font-size: 1.5rem;
  color: #0f172a;
}

.panel-desc {
  margin: 10px 0 0;
  color: #475569;
}

.panel-close {
  width: 36px;
  height: 36px;
  border: none;
  border-radius: 50%;
  background: #f1f5f9;
  color: #334155;
  font-size: 1.4rem;
  cursor: pointer;
}

.role-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.role-card {
  border: 1px solid #dbe6f3;
  border-radius: 18px;
  background: linear-gradient(180deg, #f8fbff, #ffffff);
  padding: 18px;
  text-align: left;
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.role-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 24px rgba(24, 101, 242, 0.08);
}

.role-card.is-active {
  border-color: #1865f2;
  box-shadow: 0 0 0 3px rgba(24, 101, 242, 0.12);
}

.role-card__title {
  display: block;
  font-size: 1.05rem;
  font-weight: 700;
  color: #0f172a;
  margin-bottom: 8px;
}

.role-card__desc {
  display: block;
  color: #64748b;
  line-height: 1.6;
  font-size: 0.92rem;
}

.github-role-panel__actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 22px;
  flex-wrap: wrap;
}

.secondary-btn,
.primary-btn {
  border: none;
  border-radius: 999px;
  padding: 12px 18px;
  font-size: 0.95rem;
  cursor: pointer;
}

.secondary-btn {
  background: #eef4ff;
  color: #1865f2;
}

.primary-btn {
  background: linear-gradient(135deg, #1865f2, #5aa0ff);
  color: #fff;
  box-shadow: 0 10px 18px rgba(24, 101, 242, 0.24);
}

.github-role-fade-enter-active,
.github-role-fade-leave-active {
  transition: opacity 0.22s ease;
}

.github-role-fade-enter-from,
.github-role-fade-leave-to {
  opacity: 0;
}

@media (max-width: 860px) {
  .role-grid {
    grid-template-columns: 1fr;
  }

  .github-role-panel {
    padding: 22px;
  }

  .github-role-panel__actions {
    justify-content: stretch;
  }

  .secondary-btn,
  .primary-btn {
    width: 100%;
  }
}
</style>