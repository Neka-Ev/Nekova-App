<template>
  <section class="w-full rounded-2xl bg-white/80 p-5 shadow-[0_14px_30px_rgba(30,41,59,0.08)] dark:bg-slate-900/80">
    <div class="mb-4 flex items-center justify-between">
      <h2 class="text-lg font-semibold">任务步骤</h2>
      <span class="text-xs text-slate-500 dark:text-slate-400">{{ completedCount }}/{{ steps.length }}</span>
    </div>

    <div class="mb-5">
      <div class="mb-1 flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
        <span>Flow Progress</span>
        <span>{{ progressLabel }}</span>
      </div>
      <div class="h-3 overflow-hidden rounded-full bg-slate-200/90 dark:bg-slate-700/70">
        <div
          class="h-full rounded-full bg-gradient-to-r from-violet-500 via-cyan-500 to-emerald-400 transition-all duration-700"
          :style="{ width: `${progressPercent}%` }"
        />
      </div>
    </div>

    <transition name="panel-mode" mode="out-in">
      <div v-if="!allCompleted" key="active-flow">
        <transition name="step-card" mode="out-in">
          <article
            v-if="currentStep"
            :key="currentStep.id"
            class="rounded-xl border p-3 transition-all duration-300"
            :class="stepCardClass(currentStep)"
          >
          <div class="mb-3 flex items-center justify-between gap-3 text-left">
            <span>
              <span class="text-xs uppercase tracking-wide" :class="stepBadgeClass(currentStep.status)">
                Step {{ currentStep.id }} · {{ currentStep.status }}
              </span>
              <span class="mt-1 block font-semibold">{{ currentStep.title }}</span>
            </span>
            <span class="inline-flex items-center gap-2 text-xs text-slate-500 dark:text-slate-400">
              <span v-if="currentStep.status === 'completed'" class="text-emerald-500">✔</span>
              当前任务点
            </span>
          </div>

            <StepRenderer
              :step="currentStep"
              :is-active="currentStep.status === 'active'"
              :value="values[currentStep.id]"
              :loading="loadingStepId === currentStep.id"
              :demo-state="demoState"
              @update-value="$emit('update-step-value', currentStep.id, $event)"
              @check="$emit('check-step', currentStep, $event)"
            />
          </article>
        </transition>
      </div>

      <div v-else-if="allCompleted && !showCompletionSummary" key="review-flow" class="space-y-4">
        <div class="rounded-2xl border border-cyan-300/55 bg-cyan-50/70 p-4 dark:border-cyan-400/30 dark:bg-cyan-500/10">
          <p class="text-sm font-semibold text-cyan-700 dark:text-cyan-300">所有步骤已完成</p>
          <p class="mt-1 text-xs text-slate-600 dark:text-slate-300">你可以继续观察左侧状态机，确认最后阶段的状态流转；点击下一步进入总结页。</p>
        </div>
        <div class="flex flex-wrap justify-end gap-2">
          <button
            type="button"
            class="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-700 transition hover:-translate-y-0.5 dark:border-slate-600 dark:bg-slate-800 dark:text-slate-200"
            @click="$emit('go-dashboard')"
          >
            结束并返回
          </button>
          <button
            type="button"
            class="rounded-lg bg-gradient-to-r from-violet-500 to-cyan-500 px-4 py-2 text-sm font-semibold text-white transition hover:-translate-y-0.5 hover:shadow-[0_12px_24px_rgba(6,182,212,0.35)]"
            @click="$emit('show-summary')"
          >
            下一步：查看总结
          </button>
        </div>
      </div>

      <div v-else key="summary-flow">
        <div class="rounded-2xl border border-emerald-300/60 bg-emerald-50/70 p-4 dark:border-emerald-400/30 dark:bg-emerald-500/10">
          <p class="text-sm font-semibold text-emerald-700 dark:text-emerald-300">任务点总览</p>
          <div class="mt-3 grid grid-cols-1 gap-3 md:grid-cols-2 xl:grid-cols-3">
            <article
              v-for="(step, index) in steps"
              :key="step.id"
              class="animate-[step-pop_340ms_ease-out] rounded-xl border border-emerald-200 bg-white/90 p-3 dark:border-emerald-400/25 dark:bg-slate-900/80"
              :style="{ animationDelay: `${index * 100}ms` }"
            >
              <p class="text-xs uppercase tracking-wide text-emerald-600 dark:text-emerald-300">Step {{ step.id }} · completed</p>
              <p class="mt-1 font-semibold text-slate-800 dark:text-slate-100">{{ step.title }}</p>
            </article>
          </div>
        </div>

        <transition name="congrats-fade" appear>
          <div class="mt-5 rounded-2xl border border-violet-300/50 bg-white/90 p-5 text-center shadow-[0_0_30px_rgba(139,92,246,0.18)] dark:border-violet-400/30 dark:bg-slate-900/90 dark:shadow-[0_0_36px_rgba(167,139,250,0.24)]">
            <p class="text-2xl">🎉</p>
            <h3 class="mt-1 text-lg font-bold text-violet-700 dark:text-violet-200">恭喜完成全部任务点</h3>
            <p class="mt-1 text-sm text-slate-600 dark:text-slate-300">你已完成本项目副本，可返回 Dashboard 继续挑战。</p>
            <button
              type="button"
              class="mt-4 rounded-lg bg-gradient-to-r from-violet-500 to-cyan-500 px-4 py-2 text-sm font-semibold text-white transition hover:-translate-y-0.5 hover:shadow-[0_12px_24px_rgba(6,182,212,0.35)]"
              @click="$emit('go-dashboard')"
            >
              返回 Dashboard
            </button>
          </div>
        </transition>
      </div>
    </transition>

    <p class="mt-4 text-sm" :class="statusTextClass">{{ statusMessage }}</p>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import StepRenderer from './StepRenderer.vue'

const props = defineProps({
  steps: {
    type: Array,
    default: () => [],
  },
  values: {
    type: Object,
    default: () => ({}),
  },
  demoState: {
    type: Object,
    required: true,
  },
  loadingStepId: {
    type: [Number, String, null],
    default: null,
  },
  statusMessage: {
    type: String,
    default: '',
  },
  currentStepIndex: {
    type: Number,
    default: 0,
  },
  allCompleted: {
    type: Boolean,
    default: false,
  },
  showCompletionSummary: {
    type: Boolean,
    default: false,
  },
})

defineEmits(['update-step-value', 'check-step', 'go-dashboard', 'show-summary'])

const completedCount = computed(() => props.steps.filter((item) => item.status === 'completed').length)

const progressPercent = computed(() => {
  if (!props.steps.length) {
    return 0
  }
  return Math.round((completedCount.value / props.steps.length) * 100)
})

const progressLabel = computed(() => `Step ${completedCount.value}/${props.steps.length}`)

const statusTextClass = computed(() =>
  props.statusMessage.includes('完成')
    ? 'text-emerald-600 dark:text-emerald-300'
    : 'text-slate-600 dark:text-slate-300',
)

const currentStep = computed(() => props.steps[props.currentStepIndex] || null)

const stepCardClass = (step) => {
  if (step.status === 'completed') {
    return 'border-emerald-300 bg-emerald-50/70 shadow-[0_0_22px_rgba(16,185,129,0.25)] dark:border-emerald-400/40 dark:bg-emerald-500/10'
  }
  if (step.status === 'active') {
    return 'scale-[1.01] border-cyan-300 bg-cyan-50/70 shadow-[0_0_24px_rgba(6,182,212,0.28)] dark:border-cyan-400/40 dark:bg-cyan-500/10'
  }
  return 'border-slate-200 bg-white/70 dark:border-slate-700 dark:bg-slate-900/70'
}

const stepBadgeClass = (status) => {
  if (status === 'completed') {
    return 'text-emerald-700 dark:text-emerald-300'
  }
  if (status === 'active') {
    return 'text-cyan-700 dark:text-cyan-300'
  }
  return 'text-slate-500 dark:text-slate-400'
}
</script>

<style scoped>
.step-card-enter-active,
.step-card-leave-active {
  transition: opacity 0.42s cubic-bezier(0.22, 1, 0.36, 1),
    transform 0.42s cubic-bezier(0.22, 1, 0.36, 1);
}

.step-card-enter-from {
  opacity: 0;
  transform: translateY(16px) scale(0.95);
}

.step-card-leave-to {
  opacity: 0;
  transform: translateY(30px) scale(1.12);
}

.panel-mode-enter-active,
.panel-mode-leave-active {
  transition: opacity 0.45s ease, transform 0.45s ease;
}

.panel-mode-enter-from,
.panel-mode-leave-to {
  opacity: 0;
  transform: translateY(10px);
}

.congrats-fade-enter-active,
.congrats-fade-leave-active {
  transition: opacity 0.36s ease, transform 0.36s ease;
}

.congrats-fade-enter-from,
.congrats-fade-leave-to {
  opacity: 0;
  transform: translateY(8px) scale(0.98);
}

@keyframes step-pop {
  0% {
    opacity: 0;
    transform: translateY(8px) scale(0.95);
  }
  100% {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}
</style>

