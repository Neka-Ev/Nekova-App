<template>
  <article class="kpi-card">
    <div class="kpi-head">
      <span class="kpi-label">{{ label }}</span>
      <span class="kpi-trend" :class="trendClass">{{ trend }}</span>
    </div>
    <div class="kpi-value">{{ value }}</div>
    <p class="kpi-desc">{{ description }}</p>
  </article>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  label: {
    type: String,
    required: true,
  },
  value: {
    type: String,
    required: true,
  },
  description: {
    type: String,
    default: '',
  },
  trend: {
    type: String,
    default: '',
  },
  trendType: {
    type: String,
    default: 'neutral',
  },
})

const trendClass = computed(() => {
  if (props.trendType === 'positive') {
    return 'is-positive'
  }
  if (props.trendType === 'negative') {
    return 'is-negative'
  }
  return 'is-neutral'
})
</script>

<style scoped>
.kpi-card {
  background: linear-gradient(145deg, #ffffff 0%, #f8fbff 100%);
  border: 1px solid #e6edf7;
  border-radius: 16px;
  padding: 18px;
  box-shadow: 0 10px 24px rgba(26, 54, 93, 0.08);
}

.kpi-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.kpi-label {
  font-size: 14px;
  color: #57708f;
}

.kpi-trend {
  font-size: 12px;
  border-radius: 999px;
  padding: 4px 8px;
  font-weight: 600;
}

.is-positive {
  background: #e8fff0;
  color: #0d9d58;
}

.is-negative {
  background: #fff1f1;
  color: #d13a3a;
}

.is-neutral {
  background: #eff5ff;
  color: #3566d6;
}

.kpi-value {
  font-size: 30px;
  font-weight: 700;
  color: #142641;
  margin-bottom: 8px;
}

.kpi-desc {
  margin: 0;
  color: #5f7592;
  font-size: 13px;
}
</style>

