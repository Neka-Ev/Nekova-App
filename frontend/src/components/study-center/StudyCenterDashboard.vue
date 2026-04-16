<template>
  <div class="study-center-dashboard">
    <section class="kpi-grid">
      <StatKpiCard
        label="累计登录天数"
        :value="`${profile.activeDays} 天`"
        description="连续学习时长可在此基础上继续累计"
        trend="持续上升"
        trend-type="positive"
      />
      <StatKpiCard
        label="网站累计使用时长"
        :value="formatMinutes(profile.totalOnlineMinutes)"
        description="记录你的使用时长"
        trend="跨月累计"
      />
      <StatKpiCard
        label="连续活跃天数"
        :value="`${profile.currentStreakDays} 天`"
        description="保持打卡可持续提升学习曲线"
        trend="保持中"
      />
    </section>

    <UsageTrendChart
      v-model:range="range"
      v-model:anchor-date="anchorDate"
      :usage-series="usageSeries"
      :is-refreshing="isRefreshing"
    />

    <section class="bottom-grid">
      <CommunityActivityPanel
        :range="range"
        :anchor-date="anchorDate"
        :community-stats="communityStats"
        :is-refreshing="isRefreshing"
      />
      <LeaderboardPanel :range="range" :anchor-date="anchorDate" />
    </section>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import StatKpiCard from './StatKpiCard.vue'
import UsageTrendChart from './UsageTrendChart.vue'
import CommunityActivityPanel from './CommunityActivityPanel.vue'
import LeaderboardPanel from './LeaderboardPanel.vue'

const range = defineModel('range', {
  type: String,
  default: 'week',
})

const anchorDate = defineModel('anchorDate', {
  type: String,
  default: () => new Date().toISOString().slice(0, 10),
})

const props = defineProps({
  profile: {
    type: Object,
    default: () => ({
      activeDays: 0,
      totalOnlineMinutes: 0,
      currentStreakDays: 0,
    }),
  },
  usageSeries: {
    type: Array,
    default: () => [],
  },
  communityStats: {
    type: Object,
    default: () => ({ posts: 0, likes: 0, comments: 0 }),
  },
  isRefreshing: {
    type: Boolean,
    default: false,
  },
})

const formatMinutes = (minutes) => {
  const total = Number(minutes) || 0
  const hours = Math.floor(total / 60)
  const restMinutes = total % 60

  if (hours <= 0) {
    return `${restMinutes} 分钟`
  }
  return `${hours} 小时 ${restMinutes} 分钟`
}

const profile = computed(() => props.profile)
const usageSeries = computed(() => props.usageSeries)
const communityStats = computed(() => props.communityStats)
const isRefreshing = computed(() => props.isRefreshing)
</script>

<style scoped>
.study-center-dashboard {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.bottom-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
  align-items: start;
  overflow: visible;
  position: relative;
}

@media (max-width: 1100px) {
  .kpi-grid {
    grid-template-columns: 1fr;
  }

  .bottom-grid {
    grid-template-columns: 1fr;
  }
}
</style>
