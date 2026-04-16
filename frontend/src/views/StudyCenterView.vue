<template>
  <div class="study-center-view">
    <section class="page-head">
      <h1>学习中心</h1>
      <p>展示你的学习投入与社区活跃度</p>
    </section>

    <section v-if="!isLoggedIn" class="guest-banner">
      <span style="color:red">当前为游客模式，展示的是示例数据。登录后可查看你的完整学习中心统计。</span>
      <router-link to="/login" class="banner-link">去登录</router-link>
      <router-link to="/register" class="banner-link is-secondary">去注册</router-link>
    </section>

    <div v-if="initialLoading" class="status-box">数据加载中...</div>
    <div v-else-if="error" class="status-box is-error">{{ error }}</div>
    <StudyCenterDashboard
      v-else
      v-model:range="range"
      v-model:anchor-date="anchorDate"
      :profile="profile"
      :usage-series="usageSeries"
      :community-stats="communityStats"
      :is-refreshing="isRefreshing"
    />
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref, watch } from 'vue'
import StudyCenterDashboard from '../components/study-center/StudyCenterDashboard.vue'
import { useNovaClaw } from '../composables/useNovaClaw'
import { getStudyCenterCurrentUserId, getStudyCenterStats } from '../services/studyCenterService'

const range = ref('week')
const anchorDate = ref(new Date().toISOString().slice(0, 10))
const initialLoading = ref(true)
const isRefreshing = ref(false)
const error = ref('')
const isLoggedIn = ref(false)

const profile = ref({ activeDays: 0, totalOnlineMinutes: 0, currentStreakDays: 0 })
const usageSeries = ref([])
const communityStats = ref({ posts: 0, likes: 0, comments: 0 })
const latestSnapshot = ref(null)

const { aiState, consumePendingStudySummary, setStudyCenterSnapshot, summon } = useNovaClaw()

const buildSnapshot = () => ({
  generatedAt: new Date().toISOString(),
  range: range.value,
  anchorDate: anchorDate.value,
  profile: profile.value,
  usageSeries: usageSeries.value,
  communityStats: communityStats.value,
})

const triggerStudySummaryIfNeeded = () => {
  if (!isLoggedIn.value || !consumePendingStudySummary()) {
    return
  }

  const snapshot = latestSnapshot.value || aiState.studyCenterSnapshot
  if (!snapshot) {
    return
  }

  const summaryPrompt = [
    '请根据以下学习中心统计数据，总结我的学习情况并给出建议。',
    '要求：',
    '1) 包含登录天数、学习时长趋势、社区活跃度分析；',
    '2) 给出3条可执行建议；',
    '3) 语气风趣幽默但不过度夸张。',
    '数据如下(JSON):',
    JSON.stringify(snapshot),
  ].join('\n')

  summon(summaryPrompt, '', {
    silentUserMessage: true,
    toolStatusText: '正在阅读分析用户数据',
  })
}

const syncAuthState = () => {
  isLoggedIn.value = !!getStudyCenterCurrentUserId()
}

const fetchData = async ({ silent = false } = {}) => {
  if (silent) {
    isRefreshing.value = true
  } else {
    initialLoading.value = true
  }
  error.value = ''
  syncAuthState()

  try {
    const data = await getStudyCenterStats(range.value, anchorDate.value)
    profile.value = data.profile || profile.value
    usageSeries.value = data.usageSeries || []
    communityStats.value = data.communityStats || communityStats.value

    latestSnapshot.value = buildSnapshot()
    setStudyCenterSnapshot(latestSnapshot.value)
    triggerStudySummaryIfNeeded()
  } catch {
    error.value = '学习中心数据加载失败，请稍后重试。'
  } finally {
    if (silent) {
      isRefreshing.value = false
    } else {
      initialLoading.value = false
    }
  }
}

watch([range, anchorDate], () => {
  fetchData({ silent: true })
})

onMounted(() => {
  syncAuthState()
  window.addEventListener('storage', syncAuthState)
  fetchData()
})

// Avoid stale login banner state when leaving the page component.
onUnmounted(() => {
  window.removeEventListener('storage', syncAuthState)
})
</script>

<style scoped>
.study-center-view {
  width: min(1180px, calc(100% - 64px));
  margin: 88px auto 40px;
}

.page-head {
  margin-bottom: 16px;
}

.page-head h1 {
  margin: 0;
  color: #12233f;
  font-size: 32px;
}

.page-head p {
  margin: 8px 0 0;
  color: #587090;
}

.guest-banner {
  margin-bottom: 14px;
  border: 1px solid #d8e7ff;
  background: linear-gradient(90deg, #f2f8ff 0%, #edf5ff 100%);
  border-radius: 12px;
  padding: 10px 12px;
  display: flex;
  gap: 10px;
  align-items: center;
  color: #274568;
  font-size: 13px;
}

.banner-link {
  margin-left: auto;
  text-decoration: none;
  border: 1px solid #2563eb;
  color: #fff;
  background: #2563eb;
  border-radius: 999px;
  padding: 4px 10px;
  font-weight: 600;
}

.banner-link.is-secondary {
  margin-left: 0;
  color: #2563eb;
  background: #fff;
}

.status-box {
  background: #fff;
  border: 1px solid #e6edf7;
  border-radius: 16px;
  min-height: 200px;
  display: grid;
  place-items: center;
  color: #456286;
}

.status-box.is-error {
  color: #c0392b;
}
</style>
