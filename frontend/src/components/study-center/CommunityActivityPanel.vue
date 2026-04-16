<template>
  <section class="panel">
    <header class="panel-header">
      <h3>社区活跃度</h3>
      <span class="panel-tag">{{ rangeLabel }}</span>
    </header>

    <div class="panel-content">
      <div class="donut-wrap">
        <VueApexCharts
          type="donut"
          height="240"
          :options="donutOptions"
          :series="donutSeries"
        />
      </div>

      <div class="stat-list">
        <div class="stat-item">
          <span class="dot dot-post"></span>
          <span>发帖数</span>
          <strong>{{ communityStats.posts }}</strong>
        </div>
        <div class="stat-item">
          <span class="dot dot-like"></span>
          <span>获赞数</span>
          <strong>{{ communityStats.likes }}</strong>
        </div>
        <div class="stat-item">
          <span class="dot dot-comment"></span>
          <span>评论数</span>
          <strong>{{ communityStats.comments }}</strong>
        </div>
      </div>
    </div>

    <div v-if="isRefreshing" class="panel-overlay">社区活跃度更新中...</div>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import VueApexCharts from 'vue3-apexcharts'

const props = defineProps({
  range: {
    type: String,
    required: true,
  },
  anchorDate: {
    type: String,
    required: true,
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

const rangeLabelMap = {
  day: '今日概览',
  week: '本周概览',
  month: '本月概览',
}

const toDate = (isoDate) => {
  const date = new Date(`${isoDate}T00:00:00`)
  return Number.isNaN(date.getTime()) ? new Date() : date
}

const startOfWeek = (date) => {
  const copy = new Date(date)
  const day = copy.getDay()
  const offset = day === 0 ? -6 : 1 - day
  copy.setDate(copy.getDate() + offset)
  return copy
}

const rangeLabel = computed(() => {
  const prefix = rangeLabelMap[props.range] || '统计概览'
  const base = toDate(props.anchorDate)
  if (props.range === 'day') {
    return `${prefix} · ${base.getMonth() + 1}/${base.getDate()}`
  }
  if (props.range === 'month') {
    return `${prefix} · ${base.getFullYear()}-${String(base.getMonth() + 1).padStart(2, '0')}`
  }
  const weekStart = startOfWeek(base)
  const weekEnd = new Date(weekStart)
  weekEnd.setDate(weekStart.getDate() + 6)
  return `${prefix} · ${weekStart.getMonth() + 1}/${weekStart.getDate()}-${weekEnd.getMonth() + 1}/${weekEnd.getDate()}`
})

const donutSeries = computed(() => ([
  Number(props.communityStats.posts) || 0,
  Number(props.communityStats.likes) || 0,
  Number(props.communityStats.comments) || 0,
]))

const donutOptions = {
  labels: ['发帖', '获赞', '评论'],
  legend: {
    show: false,
  },
  dataLabels: {
    enabled: true,
    formatter: (value) => `${Math.round(value)}%`,
  },
  stroke: {
    width: 0,
  },
  colors: ['#2563eb', '#06b6d4', '#22c55e'],
  plotOptions: {
    pie: {
      donut: {
        size: '68%',
      },
    },
  },
}
</script>

<style scoped>
.panel {
  position: relative;
  z-index: 1;
  background: #fff;
  border: 1px solid #e6edf7;
  border-radius: 16px;
  padding: 18px;
  box-shadow: 0 10px 24px rgba(26, 54, 93, 0.08);
  min-height: 340px;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.panel-header h3 {
  margin: 0;
  color: #142641;
}

.panel-tag {
  border-radius: 999px;
  padding: 4px 10px;
  font-size: 12px;
  color: #35527b;
  background: #eef4ff;
  font-weight: 600;
}

.panel-content {
  display: grid;
  grid-template-columns: 1fr 1fr;
  align-items: center;
  justify-items: center;
  gap: 12px;
}

.donut-wrap {
  width: 100%;
  display: flex;
  justify-content: center;
}

.stat-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  width: min(260px, 100%);
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #3a4f6a;
}

.stat-item strong {
  margin-left: auto;
  color: #142641;
}

.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

.dot-post { background: #2563eb; }
.dot-like { background: #06b6d4; }
.dot-comment { background: #22c55e; }

.panel-overlay {
  position: absolute;
  inset: 0;
  border-radius: 16px;
  display: grid;
  place-items: center;
  background: rgba(255, 255, 255, 0.55);
  color: #33547d;
  font-size: 13px;
  backdrop-filter: blur(1px);
}

@media (max-width: 900px) {
  .panel-content {
    grid-template-columns: 1fr;
  }
}
</style>

