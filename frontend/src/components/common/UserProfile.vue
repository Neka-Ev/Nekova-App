<template>
  <div
    class="nav-user-profile"
    v-if="user && user.nickname"
    @mouseenter="isMenuOpen = true"
    @mouseleave="isMenuOpen = false"
  >
    <div class="nav-user-clickable" @click="goToUserCenter" title="进入用户中心">
      <img :src="resolveAvatarUrl(user.avatarUrl) || DEFAULT_AVATAR_URL" class="nav-avatar" alt="Avatar" />

      <div class="nav-user-info">
        <div class="nav-name-row">
          <span class="nickname" :class="{ 'github-user': user.githubId }">{{ user.nickname }}</span>
          <img v-if="user.githubId" :src="githubIcon" class="github-icon-micro" alt="GitHub" />
        </div>
        <span class="nav-role" :class="user.role?.toLowerCase()">{{ getRoleLabel(user.role) }}</span>
      </div>
    </div>

    <transition name="user-menu-slide">
      <div v-if="isMenuOpen" class="nav-user-menu-shell">
        <div class="nav-user-menu">
          <button class="nav-menu-item" @click="goToResetPassword">重置密码</button>
          <button class="nav-menu-item" @click="switchAccount">切换账号</button>
          <div class="nav-menu-divider"></div>
          <button class="nav-menu-item nav-menu-item--danger" @click="handleLogout">退出登录</button>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import githubIcon from '../../assets/icons/github.svg'
import { resolveMediaUrl } from '../../services/mediaUrlService'

const router = useRouter()
const user = ref({})
const isMenuOpen = ref(false)
const emit = defineEmits(['logout'])
const DEFAULT_AVATAR_URL = '/default-images/avatars/avatar-1.svg'

onMounted(() => {
    syncUser()
    window.addEventListener('storage', syncUser)
    window.addEventListener('user-profile-updated', syncUser)
    window.addEventListener('user-updated', syncUser)
})

onUnmounted(() => {
    window.removeEventListener('storage', syncUser)
    window.removeEventListener('user-profile-updated', syncUser)
    window.removeEventListener('user-updated', syncUser)
})

const syncUser = () => {
    const userData = localStorage.getItem('user')
    if (!userData) return
    try {
        user.value = JSON.parse(userData)
    } catch (e) {
        console.error('Failed to parse user data', e)
    }
}

const resolveAvatarUrl = (url) => {
  return resolveMediaUrl(url)
}

const getRoleLabel = (role) => {
    if (!role) return ''
    const map = {
        'LEARNER': '学习者',
        'DEVELOPER': '开发者',
        'RESEARCHER': '研究员'
    }
    return map[role] || role
}

const handleLogout = () => {
    localStorage.removeItem('user')
    isMenuOpen.value = false
    emit('logout')
    window.dispatchEvent(new Event('user-logged-out'))
    router.replace('/login')
}

const goToUserCenter = () => {
    router.push('/user-center')
}

const switchAccount = () => {
  handleLogout()
}

const goToResetPassword = () => {
  isMenuOpen.value = false
  router.push('/reset-password')
}
</script>

<style scoped>
.nav-user-profile {
    position: relative;
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 4px 12px 4px 4px;
    background: #f8fafc;
    border-radius: 30px;
    border: 1px solid #e2e8f0;
    transition: all 0.2s ease;
}

.nav-user-clickable {
    display: flex;
    align-items: center;
    gap: 10px;
    cursor: pointer;
    border-radius: 30px;
    transition: all 0.2s ease;
}

.nav-user-clickable:hover {
    opacity: 0.8;
}

.nav-user-profile:hover {
    background: #f1f5f9;
    border-color: #cbd5e1;
}

.nav-avatar {
    width: 32px;
    height: 32px;
    border-radius: 50%;
    object-fit: cover;
    border: 2px solid #fff;
    box-shadow: 0 2px 4px rgba(0,0,0,0.05);
}

.nav-user-info {
    display: flex;
    flex-direction: column;
    justify-content: center;
}

.nav-name-row {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 0.85rem;
    font-weight: 600;
    color: #1e293b;
    line-height: 1.1;
}

.nickname.github-user {
    color: #2da44e;
}

.github-icon-micro {
    width: 12px;
    height: 12px;
}

.nav-role {
    font-size: 0.65rem;
    font-weight: 700;
    text-transform: uppercase;
    margin-top: 2px;
}

.nav-role.learner { color: #1976d2; }
.nav-role.developer { color: #2e7d32; }
.nav-role.researcher { color: #7b1fa2; }

.nav-user-menu-shell {
    position: absolute;
    top: calc(100% - 4px);
    right: 0;
    padding-top: 10px;
    z-index: 2400;
}

.nav-user-menu {
    min-width: 180px;
    background: rgba(255, 255, 255, 0.98);
    backdrop-filter: blur(10px);
    border: 1px solid #e2e8f0;
    border-radius: 16px;
    box-shadow: 0 18px 48px rgba(15, 23, 42, 0.14);
    padding: 8px;
    z-index: 2400;
    overflow: hidden;
}

.nav-menu-item {
    width: 100%;
    border: none;
    background: transparent;
    color: #334155;
    text-align: left;
    padding: 11px 12px;
    border-radius: 12px;
    cursor: pointer;
    transition: background-color 0.2s ease, color 0.2s ease, transform 0.2s ease;
}

.nav-menu-item:hover {
    background: #f8fafc;
    color: #0f172a;
    transform: translateY(-1px);
}

.nav-menu-divider {
    height: 1px;
    background: #e2e8f0;
    margin: 6px 4px;
}

.nav-menu-item--danger {
    color: #ef4444;
}

.nav-menu-item--danger:hover {
    background: #fef2f2;
    color: #dc2626;
}

.user-menu-slide-enter-active,
.user-menu-slide-leave-active {
    transition: opacity 0.22s ease, transform 0.22s cubic-bezier(0.22, 1, 0.36, 1);
    transform-origin: top right;
}

.user-menu-slide-enter-from,
.user-menu-slide-leave-to {
    opacity: 0;
    transform: translateY(-10px);
}
</style>