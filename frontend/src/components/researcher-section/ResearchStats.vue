<template>
  <div class="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-4">
    <TransitionGroup name="stagger-fade" tag="div" class="contents" appear>
      <div 
        v-for="(stat, index) in statsConfig" 
        :key="stat.id"
        class="group relative flex flex-col justify-between overflow-hidden rounded-2xl border border-slate-200 bg-white p-6 shadow-sm transition-all duration-300 hover:-translate-y-1 hover:border-indigo-300 hover:shadow-md dark:border-slate-800 dark:bg-slate-900 dark:hover:border-slate-600"
        :style="{ transitionDelay: `${index * 50}ms` }"
      >
        <div class="relative z-10 mb-6">
          <p class="text-sm font-bold tracking-wide text-slate-500 dark:text-slate-400">
            {{ stat.title }}
          </p>
        </div>

        <div class="relative z-10 flex items-end justify-between">
          <div>
            <div class="flex items-baseline gap-1">
              <span class="font-sans text-4xl font-extrabold tracking-tight text-slate-800 dark:text-slate-100">
                <!-- 🌟 绑定动态展示的数字 -->
                {{ displayValues[stat.id] }}
              </span>
              <span v-if="stat.suffix" class="text-sm font-semibold text-slate-500 dark:text-slate-400">{{ stat.suffix }}</span>
            </div>
            <div class="mt-2 flex items-center text-xs font-semibold whitespace-nowrap">
              <span class="text-emerald-600 dark:text-emerald-400">
                <svg class="mr-1 inline h-3.5 w-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2.5" d="M13 7h8m0 0v8m0-8l-8 8-4-4-6 6" /></svg>
                {{ stat.trend }}% 本月
              </span>
              <span class="ml-2 truncate text-slate-400 dark:text-slate-500">{{ stat.trendLabel }}</span>
            </div>
          </div>
          
          <div class="h-10 w-20 opacity-80 transition-transform duration-300 group-hover:scale-105">
            <svg viewBox="0 0 100 40" class="h-full w-full overflow-visible" fill="none" stroke-linejoin="round" stroke-linecap="round">
              <path 
                :d="stat.sparklinePath" 
                :class="stat.strokeColor"
                stroke-width="2.5" 
                class="sparkline-path"
                :style="{ strokeDasharray: stat.pathLength, strokeDashoffset: showLine ? 0 : stat.pathLength }"
              />
              <circle cx="100" :cy="stat.endY" r="3" :class="stat.fillColor" class="transition-opacity duration-500 delay-300" :style="{ opacity: showLine ? 1 : 0 }" />
            </svg>
          </div>
        </div>
      </div>
    </TransitionGroup>
  </div>
</template>

<script setup>
import { ref, reactive, watch, onMounted } from 'vue'

const props = defineProps({
  userStats: { type: Object, required: true }
})

const statsConfig =[
  { id: 'papers', title: '文献精读解析', suffix: '篇', trend: 12, trendLabel: '解析速度提升', strokeColor: 'stroke-indigo-500 dark:stroke-indigo-400', fillColor: 'fill-indigo-500 dark:fill-indigo-400', sparklinePath: 'M 0 35 Q 15 30, 25 32 T 50 20 T 75 25 T 100 5', endY: 5, pathLength: 150 },
  { id: 'experiments', title: '高保真复现', suffix: '组', trend: 8, trendLabel: '一次运行成功率', strokeColor: 'stroke-teal-500 dark:stroke-teal-400', fillColor: 'fill-teal-500 dark:fill-teal-400', sparklinePath: 'M 0 30 Q 20 20, 30 25 T 60 15 T 80 18 T 100 8', endY: 8, pathLength: 150 },
  { id: 'math', title: '底层推导掌握', suffix: '项', trend: 15, trendLabel: '理论深度加持', strokeColor: 'stroke-violet-500 dark:stroke-violet-400', fillColor: 'fill-violet-500 dark:fill-violet-400', sparklinePath: 'M 0 40 Q 10 38, 25 25 T 55 20 T 75 12 T 100 10', endY: 10, pathLength: 150 },
  { id: 'nodes', title: '知识脉络扩展', suffix: '个', trend: 5, trendLabel: '拓扑边界延展', strokeColor: 'stroke-blue-500 dark:stroke-blue-400', fillColor: 'fill-blue-500 dark:fill-blue-400', sparklinePath: 'M 0 35 L 20 25 L 40 28 L 60 15 L 80 20 L 100 2', endY: 2, pathLength: 150 },
]

const displayValues = reactive({ papers: 0, experiments: 0, math: 0, nodes: 0 })
const showLine = ref(false)

// 🌟 核心修复：防弹级平滑滚动动画，无论数据何时到达，都能准确滚动！
const animateNumber = (key, target) => {
  const start = displayValues[key] || 0
  if (start === target) return // 如果数字没变，不浪费性能
  
  let startTimestamp = null
  const duration = 1200 // 动画持续 1.2 秒
  
  const step = (timestamp) => {
    if (!startTimestamp) startTimestamp = timestamp
    const progress = Math.min((timestamp - startTimestamp) / duration, 1)
    const easeProgress = 1 - Math.pow(1 - progress, 4) // 阻尼缓动
    
    displayValues[key] = Math.floor(start + (target - start) * easeProgress)
    
    if (progress < 1) {
      window.requestAnimationFrame(step)
    } else {
      displayValues[key] = target // 确保最终值精准
    }
  }
  window.requestAnimationFrame(step)
}

// 🌟 核心修复：开启 immediate: true，只要数据一传过来（无论是初始加载还是延迟到达），瞬间触发动画！
watch(() => props.userStats, (newStats) => {
  if (!newStats) return
  statsConfig.forEach(stat => {
    if (newStats[stat.id] !== undefined) {
      animateNumber(stat.id, newStats[stat.id])
    }
  })
}, { deep: true, immediate: true })

onMounted(() => {
  setTimeout(() => { showLine.value = true }, 100)
})
</script>

<style scoped>
.stagger-fade-enter-active { transition: all 0.6s cubic-bezier(0.16, 1, 0.3, 1); }
.stagger-fade-enter-from { opacity: 0; transform: translateY(20px); }
.sparkline-path { transition: stroke-dashoffset 1.5s cubic-bezier(0.16, 1, 0.3, 1); }
</style>