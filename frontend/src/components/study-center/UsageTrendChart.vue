<template>
  <section class="panel">
    <header class="panel-header">
      <h3>网站使用时长</h3>

      <div class="controls-row">
        <div ref="windowNavRef" class="window-nav">
          <button class="nav-btn" @click="shiftWindow(-1)">◀</button>
          <button class="window-label" @click="pickerOpen = !pickerOpen">{{ periodLabel }}</button>
          <button class="nav-btn" @click="shiftWindow(1)">▶</button>

          <div v-if="pickerOpen" class="picker-popover">
            <input
              v-if="range === 'day'"
              type="date"
              :value="anchorDate"
              @change="onPickDate"
            >
            <input
              v-else-if="range === 'week'"
              type="week"
              :value="weekInputValue"
              @change="onPickWeek"
            >
            <input
              v-else
              type="month"
              :value="monthInputValue"
              @change="onPickMonth"
            >
          </div>
        </div>

        <div class="range-tabs">
          <button
            v-for="item in ranges"
            :key="item.value"
            class="range-tab"
            :class="{ 'is-active': range === item.value }"
            @click="switchRange(item.value)"
          >
            {{ item.label }}
          </button>
        </div>
      </div>
    </header>

    <VueApexCharts
      type="area"
      height="300"
      :options="chartOptions"
      :series="series"
    />

    <div v-if="isRefreshing" class="panel-overlay">正在更新视图...</div>
  </section>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import VueApexCharts from 'vue3-apexcharts'

const range = defineModel('range', {
  type: String,
  default: 'week',
})

const anchorDate = defineModel('anchorDate', {
  type: String,
  default: () => new Date().toISOString().slice(0, 10),
})

const props = defineProps({
  usageSeries: {
    type: Array,
    default: () => [],
  },
  isRefreshing: {
    type: Boolean,
    default: false,
  },
})

const pickerOpen = ref(false)
const windowNavRef = ref(null)

const ranges = [
  { label: '日视图', value: 'day' },
  { label: '周视图', value: 'week' },
  { label: '月视图', value: 'month' },
]

const toDate = (isoDate) => {
  const raw = typeof isoDate === 'string' ? isoDate : ''
  const date = new Date(`${raw}T00:00:00`)
  return Number.isNaN(date.getTime()) ? new Date() : date
}

const toISODate = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const startOfWeek = (date) => {
  const copy = new Date(date)
  const day = copy.getDay()
  const offset = day === 0 ? -6 : 1 - day
  copy.setDate(copy.getDate() + offset)
  return copy
}

const getISOWeekInfo = (date) => {
  const target = new Date(date)
  target.setHours(0, 0, 0, 0)
  target.setDate(target.getDate() + 3 - ((target.getDay() + 6) % 7))
  const weekYear = target.getFullYear()
  const firstThursday = new Date(weekYear, 0, 4)
  firstThursday.setDate(firstThursday.getDate() + 3 - ((firstThursday.getDay() + 6) % 7))
  const weekNo = 1 + Math.round((target.getTime() - firstThursday.getTime()) / (7 * 24 * 60 * 60 * 1000))
  return { weekYear, weekNo }
}

const formatDate = (date) => `${date.getMonth() + 1}月${date.getDate()}日`

const periodLabel = computed(() => {
  const base = toDate(anchorDate.value)

  if (range.value === 'day') {
    return `${base.getFullYear()}-${String(base.getMonth() + 1).padStart(2, '0')}-${String(base.getDate()).padStart(2, '0')}`
  }
  if (range.value === 'month') {
    return `${base.getFullYear()}年${base.getMonth() + 1}月`
  }

  const start = startOfWeek(base)
  const end = new Date(start)
  end.setDate(start.getDate() + 6)
  return `${formatDate(start)} - ${formatDate(end)}`
})

const monthInputValue = computed(() => {
  const base = toDate(anchorDate.value)
  return `${base.getFullYear()}-${String(base.getMonth() + 1).padStart(2, '0')}`
})

const weekInputValue = computed(() => {
  const weekStart = startOfWeek(toDate(anchorDate.value))
  const { weekYear, weekNo } = getISOWeekInfo(weekStart)
  return `${weekYear}-W${String(weekNo).padStart(2, '0')}`
})

const scaleConfig = computed(() => {
  const maxMinutes = props.usageSeries.reduce((max, item) => {
    const current = Number(item?.minutes) || 0
    return current > max ? current : max
  }, 0)

  if (maxMinutes >= 60) {
    return {
      divisor: 60,
      unit: '小时',
      decimals: maxMinutes >= 600 ? 0 : 1,
    }
  }

  return {
    divisor: 1,
    unit: '分钟',
    decimals: 0,
  }
})

const axisUnitLabel = computed(() => scaleConfig.value.unit)

const normalizeNumber = (value, precision = 2) => {
  const numeric = Number(value) || 0
  return Number(numeric.toFixed(precision))
}

const toScaled = (minutes) => normalizeNumber((Number(minutes) || 0) / scaleConfig.value.divisor, 4)

const formatScaled = (value) => {
  const numeric = Number(value) || 0
  if (scaleConfig.value.decimals === 0) {
    return String(Math.round(numeric))
  }
  return Number(numeric.toFixed(scaleConfig.value.decimals)).toString()
}

const series = computed(() => ([
  {
    name: `使用时长(${axisUnitLabel.value})`,
    data: props.usageSeries.map((item) => toScaled(item.minutes)),
  },
]))

const chartOptions = computed(() => ({
  chart: {
    toolbar: { show: false },
    zoom: { enabled: false },
    animations: {
      enabled: true,
      easing: 'easeinout',
      speed: 380,
      dynamicAnimation: {
        enabled: true,
        speed: 320,
      },
    },
  },
  xaxis: {
    categories: props.usageSeries.map((item) => item.label),
    axisBorder: { show: false },
    axisTicks: { show: false },
  },
  yaxis: {
    forceNiceScale: true,
    decimalsInFloat: scaleConfig.value.decimals,
    title: {
      text: axisUnitLabel.value,
      style: {
        color: '#5f7592',
        fontSize: '12px',
      },
    },
    labels: {
      formatter: (value) => formatScaled(value),
    },
  },
  dataLabels: { enabled: false },
  stroke: {
    curve: 'smooth',
    width: 3,
  },
  colors: ['#2563eb'],
  fill: {
    type: 'gradient',
    gradient: {
      shadeIntensity: 0.8,
      opacityFrom: 0.38,
      opacityTo: 0.06,
      stops: [0, 90, 100],
    },
  },
  grid: {
    borderColor: '#edf2fb',
    strokeDashArray: 6,
  },
  tooltip: {
    y: {
      formatter: (value) => `${formatScaled(value)} ${axisUnitLabel.value}`,
    },
  },
}))

const shiftWindow = (direction) => {
  const base = toDate(anchorDate.value)
  if (range.value === 'day') {
    base.setDate(base.getDate() + direction)
  } else if (range.value === 'week') {
    base.setDate(base.getDate() + direction * 7)
  } else {
    base.setMonth(base.getMonth() + direction)
  }
  anchorDate.value = toISODate(base)
}

const switchRange = (nextRange) => {
  if (range.value === nextRange) {
    return
  }

  const prevRange = range.value
  range.value = nextRange

  if (prevRange === 'week' && nextRange === 'day') {
    anchorDate.value = toISODate(new Date())
  }

  pickerOpen.value = false
}

const onPickDate = (event) => {
  const picked = event?.target?.value
  if (!picked) {
    return
  }
  anchorDate.value = range.value === 'week' ? toISODate(startOfWeek(toDate(picked))) : picked
  pickerOpen.value = false
}

const onPickWeek = (event) => {
  const picked = event?.target?.value
  if (!picked || !picked.includes('-W')) {
    return
  }
  const [yearText, weekText] = picked.split('-W')
  const year = Number(yearText)
  const week = Number(weekText)
  if (!Number.isFinite(year) || !Number.isFinite(week) || week <= 0) {
    return
  }

  const jan4 = new Date(year, 0, 4)
  const jan4Day = jan4.getDay() || 7
  const firstWeekStart = new Date(jan4)
  firstWeekStart.setDate(jan4.getDate() - (jan4Day - 1))
  const weekStart = new Date(firstWeekStart)
  weekStart.setDate(firstWeekStart.getDate() + (week - 1) * 7)
  anchorDate.value = toISODate(weekStart)
  pickerOpen.value = false
}

const onPickMonth = (event) => {
  const picked = event?.target?.value
  if (!picked) {
    return
  }
  anchorDate.value = `${picked}-01`
  pickerOpen.value = false
}

watch(range, () => {
  if (range.value === 'week') {
    anchorDate.value = toISODate(startOfWeek(toDate(anchorDate.value)))
  }
})

watch(() => props.isRefreshing, (refreshing) => {
  if (refreshing) {
    pickerOpen.value = false
  }
})

const handleDocumentClick = (event) => {
  if (!pickerOpen.value) {
    return
  }
  const nav = windowNavRef.value
  const target = event?.target
  if (nav && target && !nav.contains(target)) {
    pickerOpen.value = false
  }
}

onMounted(() => {
  document.addEventListener('mousedown', handleDocumentClick)
})

onBeforeUnmount(() => {
  document.removeEventListener('mousedown', handleDocumentClick)
})
</script>

<style scoped>
.panel {
  position: relative;
  background: #fff;
  border: 1px solid #e6edf7;
  border-radius: 16px;
  padding: 18px;
  box-shadow: 0 10px 24px rgba(26, 54, 93, 0.08);
}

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

.panel-header {
  display: grid;
  grid-template-columns: auto 1fr;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.panel-header h3 {
  margin: 0;
  color: #142641;
}

.controls-row {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
}

.range-tabs {
  grid-column: 3;
  justify-self: end;
  display: flex;
  gap: 8px;
}

.range-tab {
  border: 1px solid #d5e1f2;
  background: #fff;
  color: #4b6384;
  border-radius: 999px;
  padding: 6px 12px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 600;
}

.range-tab.is-active {
  background: #2563eb;
  color: #fff;
  border-color: #2563eb;
}

.window-nav {
  grid-column: 2;
  justify-self: center;
  position: relative;
  display: flex;
  align-items: center;
  gap: 8px;
}

.nav-btn,
.window-label {
  border: 1px solid #d5e1f2;
  background: #fff;
  color: #36537a;
  border-radius: 10px;
  height: 32px;
  padding: 0 12px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 600;
}

.nav-btn {
  width: 32px;
  padding: 0;
}

.window-label {
  min-width: 180px;
}

.picker-popover {
  position: absolute;
  top: 38px;
  left: 50%;
  transform: translateX(-50%);
  padding: 8px;
  border: 1px solid #dce8fb;
  border-radius: 10px;
  background: #fff;
  box-shadow: 0 8px 22px rgba(26, 54, 93, 0.16);
  z-index: 3;
}

.picker-popover input {
  border: 1px solid #cfddf2;
  border-radius: 8px;
  padding: 6px 8px;
  color: #29476b;
}

@media (max-width: 900px) {
  .panel-header {
    grid-template-columns: 1fr;
    gap: 10px;
  }

  .controls-row {
    grid-template-columns: 1fr;
    gap: 10px;
  }

  .window-nav,
  .range-tabs {
    grid-column: auto;
    justify-self: center;
  }
}
</style>

