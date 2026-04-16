<template>
  <div class="min-h-screen w-full overflow-y-auto bg-slate-50 pb-40 dark:bg-[#0B1120]">
    
    <!-- 全局悬浮反馈弹窗 (Toast) -->
    <div class="fixed right-8 top-24 z-[9999] flex flex-col gap-3 pointer-events-none">
      <transition-group name="toast">
        <div v-for="toast in toasts" :key="toast.id" 
             class="pointer-events-auto flex items-center gap-3 rounded-xl border border-white/20 bg-slate-900/90 px-5 py-3 shadow-2xl backdrop-blur-md dark:bg-white/90">
          <span class="text-lg">{{ toast.icon }}</span>
          <span class="text-sm font-bold text-white dark:text-slate-900">{{ toast.msg }}</span>
          <span class="font-mono text-sm font-black text-emerald-400 dark:text-emerald-600">+1</span>
        </div>
      </transition-group>
    </div>

    <!-- 1. 极致纯净的头部 -->
    <div class="relative w-full px-6 pb-12 pt-24">
      <div class="pointer-events-none absolute right-0 top-0 h-96 w-96 rounded-full bg-indigo-500/5 blur-[120px] dark:bg-teal-900/20"></div>
      
      <div class="relative z-10 mx-auto w-full max-w-4xl">
        <button @click="handleClose" class="group mb-12 flex items-center gap-2 text-sm font-bold text-slate-500 transition hover:text-indigo-600 dark:text-slate-400 dark:hover:text-teal-400">
          <div class="flex h-8 w-8 items-center justify-center rounded-full bg-slate-200/50 transition group-hover:bg-indigo-100 dark:bg-slate-800 dark:group-hover:bg-teal-900/50">
            <svg class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2.5" d="M10 19l-7-7m0 0l7-7m-7 7h18" /></svg>
          </div>
          返回学术矩阵
        </button>
        
        <div class="mb-5 flex gap-3">
          <span class="rounded-md bg-indigo-100/80 px-2.5 py-1 text-xs font-bold text-indigo-700 dark:bg-teal-900/40 dark:text-teal-400">{{ paper.domain }}</span>
          <span class="rounded-md border border-slate-200/60 bg-white/50 px-2.5 py-1 text-xs font-bold text-slate-500 dark:border-slate-700/50 dark:bg-slate-800/50 dark:text-slate-400">{{ paper.year }}</span>
        </div>
        
        <h1 class="font-sans text-4xl font-extrabold leading-tight tracking-tight text-slate-900 dark:text-white sm:text-5xl md:text-6xl">{{ paper.title }}</h1>
        <p class="mt-4 font-mono text-lg font-medium text-slate-500 dark:text-slate-400">{{ paper.originTitle }}</p>
        
        <div class="mt-8 flex flex-wrap gap-4">
          <a
              :href="paper.pdf_url"
              target="_blank"
              rel="noopener noreferrer"
              @click="handleAction('papers', '📖', '精读前沿文献', 'read-pdf')"
              class="flex items-center gap-2 rounded-lg bg-slate-900 px-6 py-2.5 text-sm font-bold text-white transition hover:bg-indigo-600 dark:bg-teal-600 dark:hover:bg-teal-500"
            >
              <svg class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 10v6m0 0l-3-3m3 3l3-3m2 8H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
              </svg>
              阅读 PDF (获得积分)
            </a>
          </div>
      </div>
    </div>

    <!-- 2. 深度拆解沙盒 -->
    <div class="mx-auto w-full max-w-4xl px-6 pt-4">
      <section>
        <h2 class="mb-14 text-2xl font-bold tracking-tight text-slate-800 dark:text-slate-100">深度脉络拆解</h2>
        <div class="relative">
          <div class="absolute bottom-0 left-[15px] top-4 w-[2px] bg-slate-200 dark:bg-slate-700/50"></div>
          
          <div v-for="(node, index) in paper.nodes" :key="node.id" class="relative mb-14 flex items-start gap-8 last:mb-0">
            <div class="absolute left-[15px] top-4 w-[2px] -bottom-14 transition-all duration-700 ease-in-out" :class="index < activeNode ? 'bg-indigo-500 dark:bg-teal-400' : 'bg-transparent'"></div>
            <div class="relative z-10 mt-1.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-slate-50 dark:bg-[#0B1120]">
              <div class="h-3.5 w-3.5 rounded-full transition-all duration-500" :class="[index <= activeNode ? 'bg-indigo-500 ring-4 ring-indigo-100 dark:bg-teal-400 dark:ring-teal-900/30' : 'bg-slate-300 dark:bg-slate-600', unlockingIndex === index ? 'animate-ping bg-indigo-400' : '']"></div>
            </div>

            <div class="flex-1 transition-all duration-500" :class="index <= activeNode ? 'opacity-100' : 'opacity-40 grayscale'">
              <div class="flex items-center justify-between">
                <h3 class="text-xl font-bold text-slate-800 dark:text-slate-200">{{ node.title }}</h3>
                <button v-if="index === activeNode + 1" @click="handleUnlock(index, node.id)" class="flex items-center gap-1 rounded-full bg-slate-200/50 px-3 py-1 text-xs font-bold text-indigo-600 transition hover:bg-indigo-100 dark:bg-slate-800 dark:text-teal-400 dark:hover:bg-teal-900/50" :disabled="unlockingIndex !== null">
                  <span v-if="unlockingIndex === index" class="h-3 w-3 animate-spin rounded-full border-2 border-indigo-600 border-t-transparent"></span>
                  <span v-else>+ 点亮节点</span>
                </button>
                <span v-else-if="index <= activeNode" class="text-sm font-bold text-emerald-500">已掌握 ✓</span>
              </div>
              <p class="mt-4 text-base leading-relaxed text-slate-600 dark:text-slate-400">{{ node.desc }}</p>
              
              <div v-if="index <= activeNode && node.content" class="mt-6 overflow-hidden rounded-2xl border border-slate-200/60 bg-[#1e1e1e] shadow-xl dark:bg-[#121212] dark:border-black">
                <div class="flex h-10 items-center gap-2 bg-[#252526] px-5 dark:bg-[#1a1a1a]"><div class="h-3 w-3 rounded-full bg-[#ff5f56]"></div><div class="h-3 w-3 rounded-full bg-[#ffbd2e]"></div><div class="h-3 w-3 rounded-full bg-[#27c93f]"></div></div>
                <div class="p-6 font-mono text-sm leading-relaxed text-[#d4d4d4] overflow-x-auto"><pre><code>{{ node.content }}</code></pre></div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <hr class="my-20 border-slate-200 dark:border-slate-800" />

      <!-- 3. 复现观测舱 -->
      <section v-if="paper.experiment">
        <h2 class="mb-14 text-2xl font-bold tracking-tight text-slate-800 dark:text-slate-100">核心复现与评测舱</h2>

        <!-- 环境部署 -->
        <div class="mb-20">
          <h3 class="mb-6 text-base font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">1. 环境部署配置</h3>
          <div class="overflow-hidden rounded-2xl border border-slate-200/60 bg-[#1e1e1e] shadow-lg dark:bg-[#121212] dark:border-black">
            <div class="flex items-center justify-between bg-[#252526] px-5 py-3 dark:bg-[#1a1a1a]">
              <span class="font-mono text-xs text-gray-400">Terminal (Docker / Conda)</span>
              
              <!-- 🌟 注入点 1：代码一键解析按钮 -->
              <div class="flex gap-2">
                <button @click="askCodeExplanation" class="flex items-center gap-1.5 rounded bg-indigo-500/20 px-3 py-1.5 text-xs font-bold text-indigo-300 transition hover:bg-indigo-500/40 hover:text-white">
                  <span>✨</span> 让 GlacierClaw 解析
                </button>
                <button @click="handleCopy" class="rounded bg-white/10 px-3 py-1.5 text-xs text-white transition hover:bg-white/20">复制代码</button>
              </div>

            </div>
            <div class="p-6 font-mono text-sm leading-loose text-green-400 overflow-x-auto"><pre v-html="highlightedCode"></pre></div>
          </div>
        </div>

        <!-- 消融实验 -->
        <div class="mb-20">
          <h3 class="mb-6 text-base font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">2. 消融机制剖析</h3>
          <div class="flex flex-col gap-10 md:flex-row md:items-stretch">
            <div class="flex-1 space-y-8">
              <div 
                v-for="abl in paper.experiment.ablations" :key="abl.id" 
                class="group cursor-pointer"
                @mouseenter="handleAblationEnter(abl)"
                @mouseleave="handleAblationLeave"
              >
                <div class="mb-2.5 flex justify-between text-base font-bold">
                  <span :class="hoveredAblation?.id === abl.id ? 'text-indigo-600 dark:text-teal-400' : 'text-slate-700 dark:text-slate-300'">{{ abl.name }}</span>
                  <span class="font-mono text-slate-500 dark:text-slate-400">{{ abl.score }}</span>
                </div>
                <div class="h-3 w-full overflow-hidden rounded-full bg-slate-200 dark:bg-slate-800">
                  <div 
                    class="h-full rounded-full transition-all duration-500 ease-out"
                    :class="[abl.percent === 100 ? 'bg-slate-400 dark:bg-slate-500' : (abl.percent < 60 ? 'bg-rose-400 dark:bg-rose-500' : 'bg-indigo-500 dark:bg-teal-400'), hoveredAblation?.id === abl.id ? 'opacity-100' : 'opacity-60']"
                    :style="{ width: abl.percent + '%' }"
                  ></div>
                </div>
              </div>
            </div>
            
            <div class="flex w-full shrink-0 flex-col rounded-3xl border border-slate-200 bg-white p-8 shadow-sm dark:border-slate-800 dark:bg-[#0F172A] md:w-5/12">
              <h4 class="mb-5 flex items-center gap-2 text-sm font-bold text-slate-400">学术性解释</h4>
              <p class="flex-1 text-base leading-relaxed text-slate-600 dark:text-slate-300">{{ hoveredAblation?.desc || '请将鼠标悬浮在左侧条目，静静阅读...' }}</p>
              
              <!-- 🌟 注入点 2：消融实验深度推演按钮 -->
              <button 
                v-if="hoveredAblation" 
                @click="askAblationImpact(hoveredAblation)"
                class="mt-6 flex w-full items-center justify-center gap-2 rounded-xl border border-indigo-100 bg-indigo-50/50 py-3 text-sm font-bold text-indigo-600 transition hover:bg-indigo-100 dark:border-teal-900/30 dark:bg-teal-900/10 dark:text-teal-400 dark:hover:bg-teal-900/40"
              >
                ✨ 让 GlacierClaw 剖析底层原理
              </button>
            </div>
          </div>
        </div>

        <!-- Benchmark -->
        <div>
          <h3 class="mb-6 text-base font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">3. 标准基准测试 (Benchmark)</h3>
          <div class="grid grid-cols-1 gap-8 sm:grid-cols-2">
            <div v-for="(bm, idx) in paper.experiment.benchmarks" :key="idx" class="rounded-3xl border border-slate-200 bg-white p-8 shadow-sm transition hover:shadow-md dark:border-slate-700/60 dark:bg-[#0F172A]">
              <div class="mb-8 flex items-start justify-between">
                <div>
                  <h4 class="font-sans text-lg font-bold text-slate-900 dark:text-white">{{ bm.name }}</h4>
                  <p class="mt-1.5 text-sm text-slate-500 dark:text-slate-400">评估指标：{{ bm.metric }}</p>
                </div>
                <div class="flex h-10 w-10 items-center justify-center rounded-full border border-slate-100 bg-slate-50 dark:border-slate-700 dark:bg-slate-800">
                  <svg class="h-5 w-5 text-indigo-500 dark:text-teal-400" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12l2 2 4-4M7.835 4.697a3.42 3.42 0 001.946-.806 3.42 3.42 0 014.438 0 3.42 3.42 0 001.946.806 3.42 3.42 0 013.138 3.138 3.42 3.42 0 00.806 1.946 3.42 3.42 0 010 4.438 3.42 3.42 0 00-.806 1.946 3.42 3.42 0 01-3.138 3.138 3.42 3.42 0 00-1.946.806 3.42 3.42 0 01-4.438 0 3.42 3.42 0 00-1.946-.806 3.42 3.42 0 01-3.138-3.138 3.42 3.42 0 00-.806-1.946 3.42 3.42 0 010-4.438 3.42 3.42 0 00.806-1.946 3.42 3.42 0 013.138-3.138z" /></svg>
                </div>
              </div>
              
              <div class="space-y-4">
                <div>
                  <div class="mb-2 flex items-center justify-between text-xs font-bold text-slate-700 dark:text-slate-300">
                    <div class="flex items-center gap-2">
                      <span class="flex h-4 w-4 items-center justify-center rounded bg-indigo-600 text-[10px] text-white dark:bg-teal-500">M</span>
                      <span>当前模型得分</span>
                    </div>
                    <span class="font-mono text-base">{{ bm.value }}</span>
                  </div>
                  <div class="h-2 w-full overflow-hidden rounded-full bg-slate-100 dark:bg-slate-800">
                    <div class="h-full rounded-full bg-indigo-500 dark:bg-teal-400" :style="`width: ${bm.isSOTA ? 100 : 85}%`"></div>
                  </div>
                </div>
                
                <div>
                  <div class="mb-2 flex items-center justify-between text-xs font-bold text-slate-500 dark:text-slate-400">
                    <div class="flex items-center gap-2">
                      <span class="flex h-4 w-4 items-center justify-center rounded bg-slate-300 text-[10px] text-slate-600 dark:bg-slate-700 dark:text-slate-300">B</span>
                      <span>行业 Baseline</span>
                    </div>
                    <span class="font-mono text-sm">{{ bm.isSOTA ? (bm.value * 0.85).toFixed(1) : (bm.value * 1.15).toFixed(1) }}</span>
                  </div>
                  <div class="h-2 w-full overflow-hidden rounded-full bg-slate-100 dark:bg-slate-800">
                    <div class="h-full rounded-full bg-slate-300 dark:bg-slate-600" :style="`width: ${bm.isSOTA ? 85 : 100}%`"></div>
                  </div>
                </div>
              </div>
            </div>

          </div>
        </div>

      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue' // 引入生命周期
import { useNovaClaw } from '../../composables/useNovaClaw' // 🌟 引入神枢

const props = defineProps({ paper: { type: Object, required: true } })
const emit = defineEmits(['close', 'action-trigger'])

const { setContext, summon } = useNovaClaw() // 🌟 提取方法

// 🌟 找到并替换 onMounted：
onMounted(() => {
  // 以前是 [系统环境...]，现在改为：
  setContext(`我正在深度拆解和学习顶级论文《${props.paper.title}》，请结合这篇论文的知识背景回答我。`)
})
onUnmounted(() => {
  setContext('')
})

// 🌟 找到并替换 askCodeExplanation 和 askAblationImpact：
const askCodeExplanation = () => {
  summon(`请帮我逐行解释下面这段 Docker 环境部署与训练代码，指出其中关键参数的作用：\n\n${props.paper.experiment.docker}`)
}

const askAblationImpact = () => {
  if (!hoveredAblation.value) return
  summon(`在这篇论文的消融实验中，如果“${hoveredAblation.value.name}”，得分变成了 ${hoveredAblation.value.score}。请结合深度学习原理，剖析为什么会导致这样的性能变化？`)
}

const activeNode = ref(0)
const unlockingIndex = ref(null) 
const hoveredAblation = ref(null)
const toasts = ref([])

// 本地动作过滤器。只要这个组件还没被销毁，做过一次的事绝对不会发第二次 +1
const localActionHistory = new Set()

watch(() => props.paper, (newVal) => {
  if (newVal && newVal.experiment && newVal.experiment.ablations.length > 0) {
    hoveredAblation.value = newVal.experiment.ablations[0]
  }
}, { immediate: true })

const showToast = (icon, msg) => {
  const id = Date.now()
  toasts.value.push({ id, icon, msg })
  setTimeout(() => { toasts.value = toasts.value.filter(t => t.id !== id) }, 3000)
}

const handleAction = (type, icon, msg, uniqueId = '') => {
  const globalId = `${props.paper.id}-${type}-${uniqueId}`
  if (localActionHistory.has(globalId)) return // 如果点过了，直接拦截！不弹窗也不加分
  
  localActionHistory.add(globalId)
  showToast(icon, msg)
  emit('action-trigger', type, uniqueId)
}

// 行为：点亮节点
const handleUnlock = (index, nodeId) => {
  unlockingIndex.value = index
  setTimeout(() => {
    activeNode.value = index
    unlockingIndex.value = null
    handleAction('nodes', '✨', '知识脉络扩展', nodeId)
  }, 600)
}

// 行为：复制终端代码
const handleCopy = () => {
  navigator.clipboard.writeText(props.paper.experiment.docker)
  handleAction('experiments', '🚀', '高保真复现尝试', 'copy')
}

// 消融实验防误触与阅读检测
let hoverTimer = null
const handleAblationEnter = (abl) => {
  // 1. 鼠标移上去，右边内容立刻切换展示，绝不延迟
  hoveredAblation.value = abl 
  clearTimeout(hoverTimer)
  
  // 2. 但是 +1 的奖励，必须用户盯着这段文字阅读满 1.5 秒钟才能获得
  hoverTimer = setTimeout(() => {
    handleAction('math', '💡', '底层推导解析', abl.id)
  }, 1500)
}
const handleAblationLeave = () => {
  // 3. 如果不到 1.5 秒就移开鼠标，直接取消奖励计时器
  clearTimeout(hoverTimer)
}

const handleClose = () => {
  emit('close')
  setTimeout(() => window.scrollTo({ top: 0, behavior: 'smooth' }), 50)
}

const highlightedCode = computed(() => {
  if (!props.paper.experiment) return ''
  return props.paper.experiment.docker
    .replace(/(docker|pull|run|cd|pip|install|python|import|export)/g, '<span class="text-[#c678dd]">$1</span>')
    .replace(/(-it|--gpus|-r|--task)/g, '<span class="text-[#d19a66]">$1</span>')
})
</script>

<style scoped>
.toast-enter-active, .toast-leave-active { transition: all 0.4s cubic-bezier(0.16, 1, 0.3, 1); }
.toast-enter-from { opacity: 0; transform: translateX(50px); }
.toast-leave-to { opacity: 0; transform: translateY(-20px); }

::-webkit-scrollbar { width: 8px; }
::-webkit-scrollbar-track { background: transparent; }
::-webkit-scrollbar-thumb { background-color: rgba(156, 163, 175, 0.3); border-radius: 10px; }
::-webkit-scrollbar-thumb:hover { background-color: rgba(156, 163, 175, 0.5); }
</style>