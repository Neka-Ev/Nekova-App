<template>
  <section class="rounded-2xl border border-cyan-200/70 bg-white/85 p-5 shadow-[0_16px_35px_rgba(15,23,42,0.08)] backdrop-blur transition-colors dark:border-cyan-300/20 dark:bg-slate-900/80 dark:shadow-[0_0_30px_rgba(56,189,248,0.16)]">
    <div class="flex flex-col gap-5 lg:flex-row lg:items-center lg:justify-between">
      <div class="space-y-3">
        <p class="text-xs uppercase tracking-[0.3em] text-cyan-600/90 dark:text-cyan-300/80">Developer Module</p>
        <h2 class="text-2xl font-bold text-slate-900 dark:text-white md:text-3xl">
          Lv.{{ user.level }} {{ user.title }}
        </h2>

        <div class="max-w-xl space-y-2">
          <div class="flex items-center justify-between text-sm text-slate-600 dark:text-slate-300">
            <span>XP {{ user.xp }} / {{ user.nextLevelXp }}</span>
            <span class="font-semibold text-cyan-600 dark:text-cyan-300">{{ animatedXpPercent }}%</span>
          </div>
          <div class="h-3 overflow-hidden rounded-full bg-slate-200/90 dark:bg-slate-800/90">
            <div
              class="h-full rounded-full bg-gradient-to-r from-cyan-400 via-violet-500 to-fuchsia-500 shadow-[0_0_20px_rgba(34,211,238,0.8)] transition-all duration-1000 ease-out"
              :style="{ width: `${animatedXpPercent}%` }"
            />
          </div>
        </div>
      </div>

      <div class="grid grid-cols-2 gap-3 text-sm md:min-w-[220px]">
        <div class="rounded-xl border border-emerald-300/45 bg-emerald-50/70 p-3 text-slate-700 dark:border-emerald-400/20 dark:bg-slate-800/70 dark:text-slate-200">
          <p class="text-xs uppercase tracking-widest text-emerald-600 dark:text-emerald-300">Projects</p>
          <p class="mt-1 text-xl font-semibold text-slate-900 dark:text-slate-100">{{ completedProjectCount }}</p>
        </div>
        <div class="rounded-xl border border-violet-300/45 bg-violet-50/70 p-3 text-slate-700 dark:border-violet-400/20 dark:bg-slate-800/70 dark:text-slate-200">
          <p class="text-xs uppercase tracking-widest text-violet-600 dark:text-violet-300">Skill Avg</p>
          <p class="mt-1 text-xl font-semibold text-slate-900 dark:text-slate-100">{{ averageSkillScore }}</p>
        </div>
      </div>
    </div>

    <div class="mt-6 rounded-2xl border border-slate-200/90 bg-white/80 p-4 transition-colors dark:border-slate-700/60 dark:bg-slate-950/70">
      <div class="mb-3 flex items-center justify-between text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">
        <span>Ability Radar</span>
        <span class="text-cyan-600 dark:text-cyan-300">coding / ai / system / theory</span>
      </div>

      <div class="flex justify-center">
        <svg viewBox="0 0 280 280" class="h-60" width="20rem">
          <polygon
            v-for="ring in radarRings"
            :key="ring.level"
            :points="ring.points"
            fill="none"
            stroke="rgba(148, 163, 184, 0.25)"
            stroke-width="1"
          />

          <line
            v-for="axis in radarAxes"
            :key="axis.key"
            x1="140"
            y1="140"
            :x2="axis.x"
            :y2="axis.y"
            stroke="rgba(148, 163, 184, 0.35)"
            stroke-width="1"
          />

          <polygon
            :points="valuePolygon"
            fill="rgba(34, 211, 238, 0.25)"
            stroke="rgba(34, 211, 238, 0.9)"
            stroke-width="2"
            class="transition-all duration-700"
          />

          <circle
            v-for="point in valuePoints"
            :key="point.key"
            :cx="point.x"
            :cy="point.y"
            r="4"
            fill="#22d3ee"
            class="drop-shadow-[0_0_8px_rgba(34,211,238,1)]"
          />

          <text
            v-for="axis in radarAxes"
            :key="`${axis.key}-label`"
            :x="axis.labelX"
            :y="axis.labelY"
            :text-anchor="axis.labelAnchor"
            class="fill-slate-500 dark:fill-slate-300 text-[10px] uppercase tracking-wider"
          >
            {{ axis.label }}
          </text>

          <g
            v-for="axis in radarAxes"
            :key="`${axis.key}-badge`"
          >
            <circle
              :cx="axis.badgeX"
              :cy="axis.badgeY"
              r="12"
              :fill="badgeFill(axis.value)"
              :stroke="badgeStroke(axis.value)"
              stroke-width="1.4"
            />
            <text
              :x="axis.badgeX"
              :y="axis.badgeY + 3.4"
              text-anchor="middle"
              class="text-[9px] font-semibold"
              :fill="badgeText(axis.value)"
            >
              {{ axis.value }}
            </text>
          </g>
        </svg>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'

const props = defineProps({
  user: {
    type: Object,
    required: true,
  },
  xpPercent: {
    type: Number,
    required: true,
  },
  skillScores: {
    type: Object,
    required: true,
  },
  completedProjectCount: {
    type: Number,
    default: 0,
  },
})

const animatedXpPercent = ref(0)

const skillEntries = computed(() => [
  { key: 'coding', label: 'Coding', value: Number(props.skillScores.coding || 0) },
  { key: 'ai', label: 'AI', value: Number(props.skillScores.ai || 0) },
  { key: 'system', label: 'System', value: Number(props.skillScores.system || 0) },
  { key: 'theory', label: 'Theory', value: Number(props.skillScores.theory || 0) },
])

const averageSkillScore = computed(() => {
  const total = skillEntries.value.reduce((sum, skill) => sum + skill.value, 0)
  return Math.round(total / skillEntries.value.length)
})

const polarToCartesian = (angle, radius) => {
  const center = 140
  return {
    x: center + radius * Math.cos(angle),
    y: center + radius * Math.sin(angle),
  }
}

const radarAxes = computed(() => {
  const axisRadius = 90
  const labelRadius = 124
  const badgeRadius = 104
  return skillEntries.value.map((skill, index) => {
    const angle = -Math.PI / 2 + (index * Math.PI * 2) / skillEntries.value.length
    const axisPoint = polarToCartesian(angle, axisRadius)
    const labelPoint = polarToCartesian(angle, labelRadius)
    const badgePoint = polarToCartesian(angle, badgeRadius)

    const side = index === 0 ? 'top' : index === 1 ? 'right' : index === 2 ? 'bottom' : 'left'
    const labelAnchor = side === 'left' ? 'end' : side === 'right' ? 'start' : 'middle'

    return {
      key: skill.key,
      label: skill.label,
      value: skill.value,
      x: axisPoint.x,
      y: axisPoint.y,
      labelX: side === 'left' ? labelPoint.x - 6 : side === 'right' ? labelPoint.x + 6 : labelPoint.x,
      labelY: side === 'top' ? labelPoint.y - 2 : side === 'bottom' ? labelPoint.y + 4 : labelPoint.y + 3,
      badgeX: side === 'left' ? badgePoint.x - 1.5 : side === 'right' ? badgePoint.x + 1.5 : badgePoint.x,
      badgeY: side === 'top' ? badgePoint.y + 2 : side === 'bottom' ? badgePoint.y - 1 : badgePoint.y,
      labelAnchor,
    }
  })
})

const radarRings = computed(() => {
  const levels = [25, 50, 75, 100]
  return levels.map((level) => {
    const radius = (90 * level) / 100
    const points = skillEntries.value
      .map((_, index) => {
        const angle = -Math.PI / 2 + (index * Math.PI * 2) / skillEntries.value.length
        const point = polarToCartesian(angle, radius)
        return `${point.x},${point.y}`
      })
      .join(' ')

    return { level, points }
  })
})

const valuePoints = computed(() =>
  skillEntries.value.map((skill, index) => {
    const angle = -Math.PI / 2 + (index * Math.PI * 2) / skillEntries.value.length
    const radius = (90 * skill.value) / 100
    const point = polarToCartesian(angle, radius)
    return { key: skill.key, x: point.x, y: point.y }
  }),
)

const valuePolygon = computed(() => valuePoints.value.map((point) => `${point.x},${point.y}`).join(' '))

const clampValue = (value) => Math.max(0, Math.min(100, Number(value) || 0))

const badgeHue = (value) => {
  // Low value -> warm (red/orange), high value -> cool success (green/cyan).
  const normalized = clampValue(value) / 100
  return Math.round(8 + normalized * 165)
}

const badgeFill = (value) => `hsla(${badgeHue(value)}, 85%, 55%, 0.24)`
const badgeStroke = (value) => `hsl(${badgeHue(value)}, 88%, 44%)`
const badgeText = (value) => `hsl(${badgeHue(value)}, 92%, 32%)`

watch(
  () => props.xpPercent,
  (value) => {
    animatedXpPercent.value = value
  },
)

onMounted(() => {
  requestAnimationFrame(() => {
    animatedXpPercent.value = props.xpPercent
  })
})
</script>

