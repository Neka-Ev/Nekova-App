<template>
  <div class="relative w-full overflow-hidden transition-colors duration-300 bg-slate-50 dark:bg-[#0B1120]">
    <transition name="fade-slide" mode="out-in">
      
      <!-- 主页面 -->
      <div v-if="!activePaper" class="researcher-layout min-h-screen w-full pb-32 pt-24 relative">
        <div class="relative z-10 mx-auto w-full max-w-[1400px] px-6 text-left">
          
          <!-- ================= 1. 新增：顶部欢迎横幅 ================= -->
          <div class="welcome-canvas">
            <img src="/src/assets/icons/openclaw-dark.svg" alt="NovaClaw" class="canvas-mascot" />
            <div class="canvas-text">
              <h1 class="title">你好！我是GlacierClaw，<br>开启你的AI人工智能之旅</h1>
              <p class="subtitle">有任何问题都可以点击Mao唤醒我</p>
            </div>
          </div>

          <!-- 原有的副标题，保留一点研究员的调性 -->
          <header class="header-glow mb-14 border-b border-slate-200 pb-8 dark:border-slate-800">
            <h1 class="font-sans text-4xl font-extrabold tracking-tight text-slate-900 dark:text-white sm:text-5xl">
              探索前沿 <span class="text-indigo-600 dark:text-teal-400">重构真知</span>
            </h1>
            <p class="mt-4 max-w-xl text-base font-medium leading-relaxed text-slate-500 dark:text-slate-400">
              在这里追踪全球顶级会议的最新脉动，深度拆解核心逻辑，并在高性能观测舱中完成你的首次复现。
            </p>

            <!-- 🌟 每日名言打字机 -->
            <div class="mt-8 flex items-start gap-3 max-w-2xl">
              <div class="mt-1 shrink-0 text-indigo-300 dark:text-teal-600">
                <svg class="h-4 w-4" fill="currentColor" viewBox="0 0 24 24">
                  <path d="M14.017 21v-7.391c0-5.704 3.731-9.57 8.983-10.609l.995 2.151c-2.432.917-3.995 3.638-3.995 5.849h4v10h-9.983zm-14.017 0v-7.391c0-5.704 3.748-9.57 9-10.609l.996 2.151c-2.433.917-3.996 3.638-3.996 5.849h3.983v10h-9.983z"/>
                </svg>
              </div>
              <p class="min-h-[1.5rem] text-sm italic leading-relaxed text-slate-400 dark:text-slate-500">
                <!-- 加载中骨架 -->
                <span v-if="quoteLoading && !displayedQuote" class="inline-flex gap-1">
                  <span class="h-2 w-32 animate-pulse rounded bg-slate-200 dark:bg-slate-700 inline-block"></span>
                  <span class="h-2 w-24 animate-pulse rounded bg-slate-200 dark:bg-slate-700 inline-block"></span>
                </span>
                <!-- 打字机文字 -->
                <template v-else>
                  <span>{{ displayedQuote }}</span>
                  <span
                    class="ml-0.5 inline-block w-0.5 h-3.5 bg-indigo-400 dark:bg-teal-500 align-middle"
                    :class="showCursor ? 'opacity-100' : 'opacity-0'"
                    style="transition: opacity 0.12s"
                  ></span>
                </template>
              </p>
            </div>
          </header>

          <section class="mb-16">
            <ResearchStats :userStats="userStats" />
          </section>

          <section class="mb-24">
            <div class="mb-8 flex items-end justify-between border-b border-slate-200 pb-4 dark:border-slate-800">
              <div>
                <h2 class="text-2xl font-bold tracking-tight text-slate-800 dark:text-slate-100">前沿学术脉动</h2>
                <p class="mt-2 text-sm text-slate-500 dark:text-slate-400">精选改变世界格局的顶级学术成果，点击卡片进入全景式拆解舱。</p>
              </div>
              <button @click="$router.push('/all-papers')" class="text-sm font-bold text-indigo-600 transition hover:text-indigo-700 dark:text-teal-400 dark:hover:text-teal-300">
                查看全部文献 &rarr;
              </button>
            </div>

            <div v-if="isLoading" class="flex items-center justify-center py-24">
              <div class="w-8 h-8 rounded-full border-4 border-indigo-200 border-t-indigo-600 animate-spin dark:border-teal-800 dark:border-t-teal-400"></div>
              <span class="ml-3 text-sm text-slate-400 dark:text-slate-500">正在从学术收割机拉取数据...</span>
            </div>

            <div v-else-if="loadError" class="flex flex-col items-center justify-center gap-4 py-24">
              <p class="text-sm text-red-400 dark:text-red-500">{{ loadError }}</p>
              <button @click="fetchPapers" class="rounded-xl bg-indigo-50 px-4 py-2 text-sm text-indigo-600 transition-colors hover:bg-indigo-100 dark:bg-indigo-950 dark:text-indigo-400 dark:hover:bg-indigo-900">
                重新加载
              </button>
            </div>

            <PaperGallery v-else :papers="featuredPapers" @open-paper="handleOpenPaper" />
          </section>

          <section class="mb-20">
            <AcademicFeed />
          </section>

          <!-- ================= 2. 新增：AI 炼丹社区入口 ================= -->
          <section class="community-section border-t border-slate-200 dark:border-slate-800">
            <div class="community-feature-block">
              <!-- 图标 -->
              <div class="feature-icon">
                <svg viewBox="0 0 24 24" width="56" height="56" stroke="currentColor" stroke-width="1.5" fill="none" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path>
                  <circle cx="9" cy="7" r="4"></circle>
                  <path d="M23 21v-2a4 4 0 0 0-3-3.87"></path>
                  <path d="M16 3.13a4 4 0 0 1 0 7.75"></path>
                </svg>
              </div>
              <!-- 标题 -->
              <h3 class="feature-title">AI 炼丹社区</h3>
              <!-- 介绍描述 -->
              <p class="feature-desc">
                加入我们的圈子，与志同道合的开发者一起交流模型、分享经验、答疑解惑。
              </p>
              <!-- 纯文本蓝色入口 -->
              <router-link to="/forum" class="text-link-enter">
                加入社区 &rarr;
              </router-link>
            </div>
          </section>
        </div>
      </div>
      
      <!-- 工作台 -->
      <PaperWorkspace 
        v-else 
        :paper="activePaper" 
        @close="activePaper = null" 
        @action-trigger="handleActionTrigger"
      />
    </transition>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, computed } from 'vue'
import axios from 'axios'
import ResearchStats from '../researcher-section/ResearchStats.vue'
import PaperGallery from '../researcher-section/PaperGallery.vue'
import PaperWorkspace from '../researcher-section/PaperWorkspace.vue'
import AcademicFeed from '../researcher-section/AcademicFeed.vue'
import { resolveResearcherApiUrl } from '../../services/researcherApiService'

// ==========================================
// 1. 积分系统（完整保留原逻辑）
// ==========================================
const currentUserId = ref(1)

const userStats = reactive({
  papers: 0, experiments: 0, math: 0, nodes: 0
})

const fetchUserStats = async () => {
  try {
    const res = await axios.get(resolveResearcherApiUrl(`stats/${currentUserId.value}`))
    Object.assign(userStats, res.data)
  } catch (error) {
    console.error("❌ 历史积分同步失败", error)
  }
}

const actionHistory = reactive(new Set())

const handleActionTrigger = async (type, uniqueId) => {
  const globalId = `${activePaper.value?.id}-${type}-${uniqueId}`
  if (!actionHistory.has(globalId)) {
    actionHistory.add(globalId)
    userStats[type]++
    try {
      await axios.post(resolveResearcherApiUrl('stats/update'), {
        user_id: currentUserId.value,
        action_type: type
      })
    } catch (error) {
      console.error("数据库存入失败！", error)
    }
  }
}

// ==========================================
// 2. 论文数据（完整保留原逻辑）
// ==========================================
const globalPapers = ref([])
const isLoading = ref(false)
const loadError = ref(null)

const fetchPapers = async () => {
  isLoading.value = true
  loadError.value = null
  try {
    const { data } = await axios.get(resolveResearcherApiUrl('papers'))
    globalPapers.value = data
  } catch (err) {
    loadError.value = err.response?.data?.detail || '数据加载失败，请检查后端服务是否启动'
  } finally {
    isLoading.value = false
  }
}

const featuredPapers = computed(() => globalPapers.value.slice(0, 4))

const activePaper = ref(null)
const handleOpenPaper = (paperId) => {
  activePaper.value = globalPapers.value.find(p => p.id === paperId) || null
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

// ==========================================
// 🌟 3. 每日名言打字机（新增）
// ==========================================
const displayedQuote = ref('')
const quoteLoading   = ref(false)
const showCursor     = ref(true)

let typingTimer  = null
let cursorTimer  = null

const startCursorBlink = () => {
  cursorTimer = setInterval(() => {
    showCursor.value = !showCursor.value
  }, 530)
}

const typeWriter = (text) => {
  displayedQuote.value = ''
  let i = 0
  typingTimer = setInterval(() => {
    if (i < text.length) {
      displayedQuote.value += text[i++]
    } else {
      clearInterval(typingTimer)
      // 打完 3 秒后光标静止消失
      setTimeout(() => {
        clearInterval(cursorTimer)
        showCursor.value = false
      }, 3000)
    }
  }, 48)
}

const FALLBACK_QUOTES = [
  '真正的发现之旅，不在于找到新的风景，而在于拥有全新的眼光。',
  '我们所知道的是一滴水，我们不知道的是一片海洋。— Isaac Newton',
  '想象力比知识更重要，知识是有限的，而想象力概括着世界的一切。— Albert Einstein',
  '在人工智能的时代，最珍贵的不是算力，而是提出正确问题的能力。',
  '每一篇论文都是人类认知边界上的一块砖，渺小却不可或缺。',
]

const fetchQuote = async () => {
  quoteLoading.value = true
  startCursorBlink()
  try {
    const { data } = await axios.get(resolveResearcherApiUrl('quote'))
    typeWriter(data.quote)
  } catch {
    // 接口失败时随机兜底，永不白屏
    const fallback = FALLBACK_QUOTES[Math.floor(Math.random() * FALLBACK_QUOTES.length)]
    typeWriter(fallback)
  } finally {
    quoteLoading.value = false
  }
}

// ==========================================
// 4. 挂载：三路并行，互不阻塞
// ==========================================
onMounted(() => {
  fetchPapers()
  fetchUserStats()
  fetchQuote()      // 🌟 新增
})

onUnmounted(() => {
  clearInterval(typingTimer)
  clearInterval(cursorTimer)
})
</script>

<style scoped>
/* 原有动画保持不变 */

.fade-slide-enter-active, .fade-slide-leave-active {
  transition: all 0.3s ease-in-out;
}
.fade-slide-enter-from { opacity: 0; transform: translateY(20px); }
.fade-slide-leave-to   { opacity: 0; transform: translateY(-20px); }

/* 🌟 流光渐变边框：每次刷新 hue 值随机微偏移 */
.header-glow {
  border-bottom: 1px solid transparent;
  border-image: linear-gradient(
    90deg,
    transparent 0%,
    rgba(99, 102, 241, 0.5) 30%,
    rgba(20, 184, 166, 0.5) 70%,
    transparent 100%
  ) 1;
  animation: border-flow 6s linear infinite;
}

@keyframes border-flow {
  0%   { border-image-source: linear-gradient(90deg, transparent, rgba(99,102,241,0.5), rgba(20,184,166,0.5), transparent); }
  33%  { border-image-source: linear-gradient(90deg, transparent, rgba(139,92,246,0.5), rgba(6,182,212,0.5), transparent); }
  66%  { border-image-source: linear-gradient(90deg, transparent, rgba(79,70,229,0.6), rgba(45,212,191,0.5), transparent); }
  100% { border-image-source: linear-gradient(90deg, transparent, rgba(99,102,241,0.5), rgba(20,184,166,0.5), transparent); }
}

/* ================= 新增：顶部欢迎横幅样式 (带夜间模式适配) ================= */
.welcome-canvas { 
  width: 100%; 
  padding-bottom: 40px; 
  display: flex; 
  justify-content: center; 
  align-items: center; 
  gap: 32px; 
}
.canvas-mascot { 
  width: 120px; 
  height: 120px; 
  opacity: 0.95; 
}
@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
}
.canvas-text { 
  display: flex; 
  flex-direction: column; 
  gap: 8px; 
  text-align: left; 
}
.title { 
  font-size: 1.8rem; 
  font-weight: 800; 
  color: #1e293b; 
  line-height: 1.3; 
  margin: 0; 
  transition: color 0.3s;
}
.subtitle { 
  font-size: 1rem; 
  color: #64748b; 
  margin: 0; 
  line-height: 1.6; 
  transition: color 0.3s;
}
/* 夜间模式适配 */
.dark .title { color: #f8fafc; }
.dark .subtitle { color: #94a3b8; }


/* ================= 新增：学习社区入口样式 (带夜间模式适配) ================= */
.community-section { 
  width: 100%; 
  display: flex; 
  justify-content: center; 
  padding: 60px 0 80px 0; 
  margin-top: 40px;
}
.community-feature-block { 
  display: flex; 
  flex-direction: column; 
  align-items: center; 
  text-align: center; 
  max-width: 500px; 
}
.feature-icon { 
  margin-bottom: 24px; 
  color: #1e293b; 
  transition: color 0.3s;
}
.feature-title { 
  font-size: 1.5rem; 
  font-weight: 700; 
  color: #1e293b; 
  margin: 0 0 16px 0; 
  transition: color 0.3s;
}
.feature-desc { 
  font-size: 1.05rem; 
  color: #64748b; 
  line-height: 1.6; 
  margin: 0 0 24px 0; 
  transition: color 0.3s;
}
/* 夜间模式适配 */
.dark .feature-icon { color: #f8fafc; }
.dark .feature-title { color: #f8fafc; }
.dark .feature-desc { color: #94a3b8; }

/* 纯蓝字入口链接 */
.text-link-enter { 
  font-size: 1.1rem; 
  font-weight: 600; 
  color: #4f46e5; /* 配合研究员界面的 indigo-600 靛蓝配色 */
  text-decoration: none; 
  transition: all 0.2s ease; 
  padding: 8px 16px; 
}
.dark .text-link-enter { color: #5eead4; } /* 夜间模式使用 teal-400 */

.text-link-enter:hover { 
  color: #4338ca; 
  text-decoration: underline; 
}
.dark .text-link-enter:hover { color: #2dd4bf; }
</style>