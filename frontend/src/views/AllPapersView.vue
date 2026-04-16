<template>
  <div class="relative min-h-screen w-full bg-slate-50 transition-colors duration-300 dark:bg-[#0B1120]">
    
    <transition name="fade-slide" mode="out-in">
      
      <!-- 1. 资源库大厅 -->
      <div v-if="!activePaper" class="relative w-full pb-32">
        
        <!-- 极简通顶 Header -->
        <div class="sticky top-0 z-40 bg-white/80 px-6 pb-8 pt-24 backdrop-blur-xl border-b border-slate-200 shadow-sm dark:bg-[#0F172A]/80 dark:border-slate-800">
          <div class="mx-auto max-w-[1400px]">
            <button 
              @click="router.push('/')"
              class="mb-6 flex items-center gap-2 text-sm font-bold text-slate-500 transition hover:text-indigo-600 dark:text-slate-400 dark:hover:text-teal-400"
            >
              <div class="flex h-8 w-8 items-center justify-center rounded-full bg-slate-100 transition hover:bg-indigo-100 dark:bg-slate-800 dark:hover:bg-teal-900/50">
                <svg class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2.5" d="M10 19l-7-7m0 0l7-7m-7 7h18" /></svg>
              </div>
              返回研究员控制台
            </button>
            
            <h1 class="font-sans text-4xl font-extrabold tracking-tight text-slate-900 dark:text-white sm:text-5xl">
              文献架构 <span class="text-indigo-600 dark:text-teal-400">全景解析库</span>
            </h1>
            
            <div class="mt-8 flex flex-col gap-6 md:flex-row md:items-center md:justify-between">
              <!-- 动态领域过滤器 Tab -->
              <div class="flex gap-4 overflow-x-auto pb-2 custom-scrollbar">
                <button 
                  v-for="domain in uniqueDomains" :key="domain"
                  @click="activeDomain = domain"
                  class="whitespace-nowrap rounded-full px-5 py-2 text-sm font-bold transition-all"
                  :class="activeDomain === domain ? 'bg-slate-900 text-white dark:bg-teal-500 dark:text-slate-900' : 'bg-slate-100 text-slate-600 hover:bg-slate-200 dark:bg-slate-800 dark:text-slate-400 dark:hover:bg-slate-700'"
                >
                  {{ domain }}
                </button>
              </div>

              <!-- 全局搜索框 -->
              <div class="relative w-full md:w-96 shrink-0">
                <div class="absolute inset-y-0 left-0 flex items-center pl-4 pointer-events-none">
                  <svg class="h-5 w-5 text-slate-400" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" /></svg>
                </div>
                <input 
                  v-model="searchQuery" 
                  type="text" 
                  class="block w-full rounded-full border-0 bg-slate-100 py-3 pl-12 pr-4 text-sm font-medium text-slate-900 transition focus:bg-white focus:ring-2 focus:ring-indigo-500 dark:bg-slate-800 dark:text-white dark:focus:bg-[#0B1120] dark:focus:ring-teal-500" 
                  placeholder="搜索论文标题、领域..." 
                />
              </div>
            </div>
          </div>
        </div>

        <!-- 瀑布流卡片展示区 -->
        <div class="mx-auto w-full max-w-[1400px] px-6 pt-12">
          <div class="mb-6">
            <p class="text-sm font-bold text-slate-500 dark:text-slate-400">
              共收录 <span class="text-indigo-600 dark:text-teal-400">{{ filteredPapers.length }}</span> 篇精读文献
            </p>
          </div>

          <PaperGallery :papers="filteredPapers" @open-paper="handleOpenPaper" />

          <!-- 空状态 -->
          <div v-if="filteredPapers.length === 0" class="py-32 text-center text-slate-400">
            <svg class="mx-auto mb-4 h-16 w-16 opacity-30" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.5" d="M19 11H5m14 0a2 2 0 012 2v6a2 2 0 01-2 2H5a2 2 0 01-2-2v-6a2 2 0 012-2m14 0V9a2 2 0 00-2-2M5 11V9a2 2 0 002-2m0 0V5a2 2 0 012-2h6a2 2 0 012 2v2M7 7h10" /></svg>
            <p class="text-lg font-bold">暂无匹配的文献档案</p>
          </div>
        </div>

      </div>

      <!-- 2. 全景工作台 (复用完美组件) -->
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
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { resolveResearcherApiUrl } from '../services/researcherApiService'
import PaperGallery from '../components/researcher-section/PaperGallery.vue'
import PaperWorkspace from '../components/researcher-section/PaperWorkspace.vue'

const router = useRouter()

// ==========================================
// 1. 数据源管理 (可对接真实后端)
// ==========================================
const allPapers = ref([
])

// ==========================================
// 2. 搜索与过滤逻辑
// ==========================================
const searchQuery = ref('')
const activeDomain = ref('全部领域')

// 🌟 自动提取数据库中的所有独立领域，生成 Tab 栏
const uniqueDomains = computed(() => {
  const domains = new Set(allPapers.value.map(p => p.domain))
  return ['全部领域', ...Array.from(domains)]
})

const filteredPapers = computed(() => {
  let result = allPapers.value
  if (activeDomain.value !== '全部领域') {
    result = result.filter(p => p.domain === activeDomain.value)
  }
  if (searchQuery.value.trim()) {
    const q = searchQuery.value.toLowerCase()
    result = result.filter(p => p.title.toLowerCase().includes(q) || p.originTitle.toLowerCase().includes(q) || p.domain.toLowerCase().includes(q))
  }
  return result
})

// ==========================================
// 3. 工作台状态联动
// ==========================================
const activePaper = ref(null)

const handleOpenPaper = (paperId) => {
  activePaper.value = allPapers.value.find(p => p.id === paperId) || null
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const handleActionTrigger = async (type, uniqueId) => {
  const globalId = `${activePaper.value?.id}-${type}-${uniqueId}`
  
  if (!actionHistory.has(globalId)) {
    actionHistory.add(globalId) // 记录本次动作，防重复
    
    userStats[type]++ // 🌟 第一步：前端立刻 +1，给用户爽快的即时反馈
    
    try {
      // 🌟 第二步：异步发送给 Python 后端，永久存入 MySQL
      await axios.post(resolveResearcherApiUrl('stats/update'), {
        user_id: currentUserId.value,
        action_type: type
      })
      console.log(`✅ [${type}] 积分已永久保存至数据库！`)
    } catch (error) {
      console.error("数据库存入失败！", error)
    }
  }
}

onMounted(() => {
  axios.get(resolveResearcherApiUrl('papers'))
    .then(({ data }) => {
      allPapers.value = data
    })
    .catch(err => {
      console.error('论文数据获取异常：', err)
    })
})
</script>

<style scoped>
.fade-slide-enter-active, .fade-slide-leave-active { transition: all 0.3s ease-in-out; }
.fade-slide-enter-from { opacity: 0; transform: translateY(20px); }
.fade-slide-leave-to { opacity: 0; transform: translateY(-20px); }

/* 隐藏横向滚动条，但保持可滑动 */
.custom-scrollbar::-webkit-scrollbar { display: none; }
.custom-scrollbar { -ms-overflow-style: none; scrollbar-width: none; }
</style>