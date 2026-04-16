<template>
  <div class="space-y-3 rounded-lg border border-slate-200/80 bg-slate-50/70 p-3 dark:border-slate-700/80 dark:bg-slate-900/60">
    <div class="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-slate-200/80 bg-white/85 px-3 py-2 text-xs dark:border-slate-700 dark:bg-slate-900/80">
      <span class="font-semibold" :class="isActive ? 'text-cyan-700 dark:text-cyan-300' : 'text-slate-500 dark:text-slate-400'">
        状态：{{ isActive ? '可执行' : '等待解锁' }}
      </span>
      <span class="rounded-full border border-violet-300/60 bg-violet-50 px-2 py-0.5 text-violet-700 dark:border-violet-400/30 dark:bg-violet-500/10 dark:text-violet-200">
        类型：{{ step.type }}
      </span>
    </div>

    <div class="grid gap-2 md:grid-cols-2">
      <p class="rounded-md border border-cyan-200/80 bg-cyan-50/80 px-2 py-1 text-xs text-cyan-700 dark:border-cyan-400/30 dark:bg-cyan-500/10 dark:text-cyan-200">
        <span class="font-semibold">知识点：</span>{{ step.knowledge_point || '本步骤聚焦工程流程理解' }}
      </p>
      <p class="rounded-md border border-emerald-200/80 bg-emerald-50/80 px-2 py-1 text-xs text-emerald-700 dark:border-emerald-400/30 dark:bg-emerald-500/10 dark:text-emerald-200">
        <span class="font-semibold">预期结果：</span>{{ step.expected_outcome || '完成后推进状态机至下一阶段' }}
      </p>
    </div>

    <p class="text-slate-600 dark:text-slate-300">{{ step.description }}</p>

    <p
      v-if="step.state_note"
      class="rounded-md border border-violet-200 bg-violet-50 px-2 py-1 text-xs text-violet-700 dark:border-violet-400/30 dark:bg-violet-500/10 dark:text-violet-200"
    >
      状态机观察点：{{ step.state_note }}
    </p>

    <p
      v-if="step.hint"
      class="rounded-md border border-cyan-200 bg-cyan-50 px-2 py-1 text-xs text-cyan-700 dark:border-cyan-400/30 dark:bg-cyan-500/10 dark:text-cyan-200"
    >
      提示：{{ step.hint }}
    </p>

    <div v-if="step.type === 'decision'" class="space-y-2">
      <p class="font-medium text-slate-700 dark:text-slate-200">{{ step.question }}</p>
      <div class="grid gap-2">
        <button
          v-for="option in step.options"
          :key="option"
          type="button"
          class="decision-btn relative overflow-hidden rounded-lg border px-3 py-2 text-left text-sm transition-all"
          :class="decisionClass(option)"
          :disabled="!isActive"
          @click="selectDecision(option)"
        >
          {{ option }}
        </button>
      </div>
      <p v-if="decisionState === 'correct'" class="text-xs text-emerald-600 dark:text-emerald-300">{{ step.explanation || '判断正确。' }}</p>
      <p v-if="decisionState === 'wrong'" class="text-xs text-rose-600 dark:text-rose-300">答案不正确，请重试。</p>
    </div>

    <div v-else-if="step.type === 'ordering'" class="space-y-2">
      <p class="font-medium text-slate-700 dark:text-slate-200">请拖拽排序以下流程</p>
      <ul class="space-y-2">
        <li
          v-for="(item, index) in orderItems"
          :key="item"
          class="cursor-move rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm shadow-sm transition-all dark:border-slate-700 dark:bg-slate-900"
          :class="orderingStateClass"
          draggable="true"
          @dragstart="onDragStart(index)"
          @dragover.prevent
          @drop="onDrop(index)"
        >
          {{ index + 1 }}. {{ item }}
        </li>
      </ul>
      <button
        type="button"
        class="rounded-lg bg-gradient-to-r from-violet-500 to-cyan-500 px-3 py-2 text-xs font-semibold text-white transition hover:-translate-y-0.5 disabled:cursor-not-allowed disabled:opacity-50"
        :disabled="!isActive"
        @click="$emit('check', { order: orderItems })"
      >
        检查排序
      </button>
    </div>

    <div v-else-if="step.type === 'system_design'" class="space-y-2">
      <p class="font-medium text-slate-700 dark:text-slate-200">选择合适的系统模块</p>
      <div class="grid grid-cols-2 gap-2">
        <button
          v-for="module in step.modules"
          :key="module"
          type="button"
          class="rounded-lg border px-2 py-2 text-xs transition-all"
          :class="moduleClass(module)"
          :disabled="!isActive"
          @click="toggleModule(module)"
        >
          {{ module }}
        </button>
      </div>
      <button
        type="button"
        class="rounded-lg bg-gradient-to-r from-violet-500 to-cyan-500 px-3 py-2 text-xs font-semibold text-white transition hover:-translate-y-0.5 disabled:cursor-not-allowed disabled:opacity-50"
        :disabled="!isActive"
        @click="$emit('check', { modules: selectedModules })"
      >
        检查设计
      </button>
    </div>

    <div v-else-if="step.type === 'api_check'" class="space-y-2 text-sm">
      <p class="text-amber-700 dark:text-amber-300">点击 Check 后会推进状态机，并在左侧实时显示状态变化。</p>
      <button
        type="button"
        class="rounded-lg bg-gradient-to-r from-violet-500 to-cyan-500 px-3 py-2 text-xs font-semibold text-white transition hover:-translate-y-0.5 disabled:cursor-not-allowed disabled:opacity-50"
        :disabled="!isActive || loading"
        @click="$emit('check')"
      >
        {{ loading ? '检测中...' : 'Check' }}
      </button>
    </div>

    <div v-else>
      <button
        type="button"
        class="rounded-lg bg-gradient-to-r from-violet-500 to-cyan-500 px-3 py-2 text-xs font-semibold text-white transition hover:-translate-y-0.5 disabled:cursor-not-allowed disabled:opacity-50"
        :disabled="!isActive"
        @click="$emit('check')"
      >
        Check
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  step: {
    type: Object,
    required: true,
  },
  isActive: {
    type: Boolean,
    default: false,
  },
  value: {
    type: [Object, String, Array, null],
    default: null,
  },
  loading: {
    type: Boolean,
    default: false,
  },
  demoState: {
    type: Object,
    required: true,
  },
})

const emit = defineEmits(['check', 'update-value'])

const decisionState = ref('idle')
const dragIndex = ref(null)

const decisionSelected = computed(() => props.value?.selected || '')
const orderItems = computed(() => props.value?.order || props.step.items || [])
const selectedModules = computed(() => props.value?.modules || [])

watch(
  () => props.step.id,
  () => {
    decisionState.value = 'idle'
  },
)

const selectDecision = (option) => {
  emit('update-value', { selected: option })
  const isCorrect = option === props.step.correct
  decisionState.value = isCorrect ? 'correct' : 'wrong'
  emit('check', { selected: option, instant: true })
}

const onDragStart = (index) => {
  dragIndex.value = index
}

const onDrop = (dropIndex) => {
  if (dragIndex.value === null || dragIndex.value === dropIndex) {
    return
  }
  const nextOrder = [...orderItems.value]
  const [moved] = nextOrder.splice(dragIndex.value, 1)
  nextOrder.splice(dropIndex, 0, moved)
  dragIndex.value = null
  emit('update-value', { order: nextOrder })
}

const toggleModule = (module) => {
  const nextModules = new Set(selectedModules.value)
  if (nextModules.has(module)) {
    nextModules.delete(module)
  } else {
    nextModules.add(module)
  }
  emit('update-value', { modules: [...nextModules] })
}


const moduleClass = (module) => {
  const selected = selectedModules.value.includes(module)
  if (selected) {
    return 'border-cyan-400 bg-cyan-50 text-cyan-700 shadow-[0_0_18px_rgba(6,182,212,0.35)] dark:border-cyan-300/60 dark:bg-cyan-500/10 dark:text-cyan-200'
  }
  return 'border-slate-300 bg-white text-slate-600 opacity-70 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-300'
}

const decisionClass = (option) => {
  if (decisionSelected.value !== option) {
    return 'border-slate-300 bg-white text-slate-700 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200'
  }
  if (decisionState.value === 'correct') {
    return 'border-emerald-400 bg-emerald-50 text-emerald-700 shadow-[0_0_20px_rgba(16,185,129,0.35)] dark:border-emerald-300/70 dark:bg-emerald-500/10 dark:text-emerald-200'
  }
  if (decisionState.value === 'wrong') {
    return 'border-rose-400 bg-rose-50 text-rose-700 animate-[shake_300ms_ease-in-out] dark:border-rose-300/70 dark:bg-rose-500/10 dark:text-rose-200'
  }
  return 'border-cyan-400 bg-cyan-50 text-cyan-700 dark:border-cyan-300/70 dark:bg-cyan-500/10 dark:text-cyan-200'
}

const orderingStateClass = computed(() => {
  return 'hover:shadow-md'
})
</script>

<style scoped>
.decision-btn:active::after {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.45) 10%, transparent 60%);
  animation: ripple 0.45s ease-out;
}

@keyframes ripple {
  from {
    opacity: 0.55;
    transform: scale(0.6);
  }
  to {
    opacity: 0;
    transform: scale(1.2);
  }
}

@keyframes shake {
  0%,
  100% {
    transform: translateX(0);
  }
  25% {
    transform: translateX(-3px);
  }
  75% {
    transform: translateX(3px);
  }
}
</style>

