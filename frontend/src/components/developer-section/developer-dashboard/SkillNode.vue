<template>
  <button
    type="button"
    class="group skill-node absolute -translate-x-1/2 -translate-y-1/2"
    :class="status === 'cursor-pointer'"
    :data-locked="status === 'locked' ? 'true' : 'false'"
    :style="{ left: `${node.position.x}%`, top: `${node.position.y}%` }"
    @click="$emit('click', node)"
  >
    <span class="relative flex h-[84px] w-[84px] items-center justify-center rounded-full border text-center text-[11px] font-semibold transition-all duration-300" :class="nodeClass">
      <span class="absolute -top-1.5 rounded-full bg-black/65 px-1.5 py-0.5 text-[10px] text-white">Lv.{{ node.level }}</span>
      <span class="px-2 leading-tight">{{ node.name }}</span>
      <span
        v-if="status === 'completed'"
        class="absolute -right-1 -top-1 rounded-full border border-emerald-300/70 bg-emerald-100 px-1.5 py-0.5 text-[10px] font-bold text-emerald-700 dark:border-emerald-300/50 dark:bg-emerald-500/20 dark:text-emerald-200"
      >
        ✓
      </span>
    </span>

    <span class="pointer-events-none absolute left-1/2 top-[calc(100%+8px)] z-20 hidden w-52 -translate-x-1/2 rounded-xl border border-slate-200 bg-white/95 p-2 text-left text-xs shadow-lg group-hover:block dark:border-slate-700 dark:bg-slate-900/95">
      <span class="mb-1 block font-semibold text-slate-800 dark:text-slate-100">能力值贡献（教学流程）</span>
      <span class="block text-slate-600 dark:text-slate-300">Coding: {{ contributionPercent('coding') }}</span>
      <span class="block text-slate-600 dark:text-slate-300">AI: {{ contributionPercent('ai') }}</span>
      <span class="block text-slate-600 dark:text-slate-300">System: {{ contributionPercent('system') }}</span>
      <span class="block text-slate-600 dark:text-slate-300">Theory: {{ contributionPercent('theory') }}</span>
      <span class="mt-2 block border-t border-slate-200 pt-1 text-slate-600 dark:border-slate-700 dark:text-slate-300">完成时间: {{ formatTime(node.projectCompletedAt) }}</span>
      <span class="block text-slate-600 dark:text-slate-300">上次挑战: {{ formatTime(node.projectLastChallengeAt) }}</span>
      <span class="mt-2 block border-t border-slate-200 pt-1 text-cyan-700 dark:border-slate-700 dark:text-cyan-300">点击节点查看项目详情</span>
    </span>
  </button>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  node: {
    type: Object,
    required: true,
  },
  status: {
    type: String,
    required: true,
  },
  dominantAbility: {
    type: String,
    default: 'coding',
  },
  abilityContribution: {
    type: Object,
    default: () => ({
      coding: 0,
      ai: 0,
      system: 0,
      theory: 0,
    }),
  },
  isSelected: {
    type: Boolean,
    default: false,
  },
})

defineEmits(['click'])

const abilityPalette = {
  coding:
    'border-blue-400/70 bg-blue-100/80 text-blue-900 shadow-[0_0_24px_rgba(59,130,246,0.35)] dark:border-blue-300/60 dark:bg-blue-500/20 dark:text-blue-100 dark:shadow-[0_0_24px_rgba(96,165,250,0.45)]',
  ai: 'border-violet-400/70 bg-violet-100/80 text-violet-900 shadow-[0_0_24px_rgba(168,85,247,0.34)] dark:border-violet-300/60 dark:bg-violet-500/20 dark:text-violet-100 dark:shadow-[0_0_24px_rgba(196,181,253,0.42)]',
  system:
    'border-orange-400/70 bg-orange-100/80 text-orange-900 shadow-[0_0_24px_rgba(249,115,22,0.34)] dark:border-orange-300/60 dark:bg-orange-500/20 dark:text-orange-100 dark:shadow-[0_0_24px_rgba(253,186,116,0.42)]',
  theory:
    'border-emerald-400/70 bg-emerald-100/80 text-emerald-900 shadow-[0_0_24px_rgba(16,185,129,0.34)] dark:border-emerald-300/60 dark:bg-emerald-500/20 dark:text-emerald-100 dark:shadow-[0_0_24px_rgba(110,231,183,0.42)]',
}

const nodeClass = computed(() => {
  const selectedClass = props.isSelected
    ? 'ring-2 ring-cyan-500/75 ring-offset-2 ring-offset-white dark:ring-cyan-300/70 dark:ring-offset-slate-950'
    : ''

  if (props.status === 'locked') {
    return `${selectedClass} border-slate-300 bg-slate-200/85 text-slate-500 shadow-none dark:border-slate-600 dark:bg-slate-700/50 dark:text-slate-300`
  }

  const abilityClass = abilityPalette[props.dominantAbility] || abilityPalette.coding
  const stateClass =
    props.status === 'completed'
      ? 'opacity-100'
      : 'animate-breathe-glow opacity-95 group-hover:scale-110 group-hover:shadow-[0_0_42px_rgba(34,211,238,0.72)]'

  return `${selectedClass} ${abilityClass} ${stateClass}`
})

const contributionPercent = (ability) => {
  const key = String(ability || '').toLowerCase()
  const value = Number(props.abilityContribution?.[key] || 0)
  return `${Math.max(0, Math.min(100, Math.round(value)))}%`
}

const formatTime = (value) => {
  const raw = String(value || '').trim()
  if (!raw) {
    return '--'
  }
  if (/^\d{4}-\d{2}-\d{2}\s\d{2}:\d{2}$/.test(raw)) {
    return raw
  }
  const parsed = new Date(raw)
  if (Number.isNaN(parsed.getTime())) {
    return raw
  }
  const pad = (num) => String(num).padStart(2, '0')
  return `${parsed.getFullYear()}-${pad(parsed.getMonth() + 1)}-${pad(parsed.getDate())} ${pad(parsed.getHours())}:${pad(parsed.getMinutes())}`
}
</script>

<style scoped>
.skill-node:hover {
  transform: translate(-50%, -50%) scale(1.06);
}

.skill-node[data-locked='true']:hover {
  transform: translate(-50%, -50%);
}

@keyframes breathe-glow {
  0% {
    transform: scale(1);
    filter: drop-shadow(0 0 8px rgba(34, 211, 238, 0.28));
  }
  50% {
    transform: scale(1.06);
    filter: drop-shadow(0 0 20px rgba(34, 211, 238, 0.56));
  }
  100% {
    transform: scale(1);
    filter: drop-shadow(0 0 8px rgba(34, 211, 238, 0.28));
  }
}

.animate-breathe-glow {
  animation: breathe-glow 1.9s ease-in-out infinite;
}
</style>

