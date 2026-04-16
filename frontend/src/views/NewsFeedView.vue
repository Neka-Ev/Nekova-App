<template>
  <div class="min-h-screen w-full bg-slate-50 transition-colors duration-300 dark:bg-[#0B1120]">
    
    <div class="bg-white px-6 pb-10 pt-24 shadow-sm dark:bg-[#0F172A]">
      <div class="mx-auto max-w-6xl">
        <button 
          @click="router.push('/')"
          class="mb-8 flex items-center gap-2 text-sm font-bold text-slate-500 transition hover:text-indigo-600 dark:text-slate-400 dark:hover:text-teal-400"
        >
          <div class="flex h-8 w-8 items-center justify-center rounded-full bg-slate-100 transition hover:bg-indigo-100 dark:bg-slate-800 dark:hover:bg-teal-900/50">
            <svg class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2.5" d="M10 19l-7-7m0 0l7-7m-7 7h18" /></svg>
          </div>
          返回研究员控制台
        </button>
        <h1 class="font-sans text-4xl font-extrabold tracking-tight text-slate-900 dark:text-white sm:text-5xl">
          学术脉络 <span class="text-indigo-600 dark:text-teal-400">实时追踪</span>
        </h1>
        <p class="mt-4 max-w-3xl text-lg font-medium text-slate-500 dark:text-slate-400">
          汇聚全网最硬核的 AI 论文速递、开源模型发布与框架革新。你可以通过关键词搜索或下方分类，快速定位你的研究视界。
        </p>
        <div class="relative mt-10 max-w-2xl">
          <div class="absolute inset-y-0 left-0 flex items-center pl-4 pointer-events-none">
            <svg class="h-5 w-5 text-slate-400" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" /></svg>
          </div>
          <input 
            v-model="searchQuery" 
            type="text" 
            class="block w-full rounded-2xl border-0 bg-slate-100 py-4 pl-12 pr-4 text-base text-slate-900 transition focus:bg-white focus:ring-2 focus:ring-indigo-500 dark:bg-slate-800/80 dark:text-white dark:focus:bg-[#0B1120] dark:focus:ring-teal-500" 
            placeholder="搜索文献名称、开源模型或技术关键词..." 
          />
        </div>
      </div>
    </div>

    <div class="mx-auto flex max-w-6xl flex-col gap-12 px-6 py-12 md:flex-row">
      
      <aside class="w-full shrink-0 md:w-64">
        <div class="sticky top-24 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-[#0F172A]">
          <h3 class="mb-4 text-xs font-bold uppercase tracking-wider text-slate-400 dark:text-slate-500">探索分类</h3>
          <nav class="flex flex-col gap-1.5">
            <button 
              v-for="category in categories" :key="category"
              @click="activeCategory = category"
              class="flex w-full items-center justify-between rounded-lg px-4 py-2.5 text-left text-sm font-bold transition-all"
              :class="activeCategory === category
                ? 'bg-indigo-50 text-indigo-700 dark:bg-teal-900/30 dark:text-teal-400'
                : 'text-slate-600 hover:bg-slate-50 dark:text-slate-400 dark:hover:bg-slate-800/50'"
            >
              {{ category }}
              <span v-if="activeCategory === category" class="h-2 w-2 rounded-full bg-indigo-500 dark:bg-teal-400"></span>
            </button>
          </nav>
        </div>
      </aside>

      <main class="flex-1">
        <div class="mb-6 flex items-center justify-between border-b border-slate-200 pb-4 dark:border-slate-800">
          <p class="text-sm font-bold text-slate-500 dark:text-slate-400">
            共找到 <span class="text-slate-900 dark:text-white">{{ filteredNews.length }}</span> 条动态
          </p>
          <div class="flex items-center gap-2">
            <span class="text-sm font-bold text-slate-400">排序依据：</span>
            <select v-model="sortBy" class="rounded-lg border-0 bg-slate-100 py-1.5 pl-3 pr-8 text-sm font-bold text-slate-700 focus:ring-2 focus:ring-indigo-500 dark:bg-slate-800 dark:text-slate-200">
              <option value="latest">最新发布</option>
              <option value="hottest">讨论热度</option>
            </select>
          </div>
        </div>

        <!-- 🔄 加载中 -->
        <div v-if="isLoading" class="flex items-center justify-center py-24">
          <div class="w-8 h-8 rounded-full border-4 border-indigo-200 border-t-indigo-600 animate-spin dark:border-teal-800 dark:border-t-teal-400"></div>
          <span class="ml-3 text-sm text-slate-400">正在拉取最新动态...</span>
        </div>

        <!-- ✅ 卡片列表 -->
        <div v-else class="relative min-h-[500px]">
          <TransitionGroup name="list" tag="div" class="flex flex-col gap-6">
            
            <div 
              v-for="news in filteredNews" :key="news.id"
              class="group cursor-pointer rounded-2xl border border-slate-200 bg-white p-6 shadow-sm transition hover:-translate-y-1 hover:shadow-xl hover:shadow-indigo-500/10 dark:border-slate-800 dark:bg-[#0F172A] dark:hover:shadow-teal-500/10"
              @click="router.push(`/news/${news.id}`)"
            >
              <div class="mb-3 flex items-center justify-between">
                <div class="flex items-center gap-3">
                  <span class="rounded bg-slate-100 px-2 py-1 text-[11px] font-black uppercase tracking-wider text-slate-600 dark:bg-slate-800 dark:text-slate-400">{{ news.tag }}</span>
                  <span class="text-xs font-bold text-slate-400">{{ news.time }}</span>
                </div>
                <div v-if="news.heat > 80" class="flex items-center gap-1 text-xs font-bold text-rose-500 dark:text-rose-400">
                  <svg class="h-3 w-3" fill="currentColor" viewBox="0 0 20 20"><path fill-rule="evenodd" d="M12.395 2.553a1 1 0 00-1.45-.385c-.345.23-.614.558-.822.88-.214.33-.403.713-.57 1.116-.334.804-.614 1.768-.84 2.734a31.365 31.365 0 00-.613 3.58 2.64 2.64 0 01-.945-1.067c-.328-.68-.398-1.534-.398-2.654A1 1 0 005.05 6.05 6.981 6.981 0 003 11a7 7 0 1011.95-4.95c-.592-.591-.98-1.245-1.18-1.805a3.178 3.178 0 01-.067-.282v-.004z" clip-rule="evenodd"/></svg>
                  {{ news.heat }} 热度
                </div>
              </div>

              <h2 class="mb-3 text-xl font-bold text-slate-900 group-hover:text-indigo-600 dark:text-slate-100 dark:group-hover:text-teal-400 transition-colors">
                {{ news.title }}
              </h2>
              <p class="mb-6 text-sm leading-relaxed text-slate-600 dark:text-slate-400">{{ news.desc }}</p>

              <div class="flex items-center gap-4 border-t border-slate-100 pt-4 dark:border-slate-800/80"
                   @click.stop>
                <!-- 阻止冒泡：底部按钮区域不触发卡片跳转 -->
                <button 
                  @click="router.push(`/news/${news.id}`)"
                  class="text-sm font-bold text-indigo-600 transition hover:text-indigo-800 dark:text-teal-400 dark:hover:text-teal-300"
                >
                  阅读详情 &rarr;
                </button>
                <button 
                  @click="callNovaClaw(news)"
                  class="ml-auto flex items-center gap-1.5 rounded-lg border border-indigo-100 bg-indigo-50 px-3 py-1.5 text-xs font-bold text-indigo-700 transition hover:bg-indigo-100 dark:border-teal-900/30 dark:bg-teal-900/20 dark:text-teal-400"
                >
                  ✨ 让 GlacierClaw 总结提炼
                </button>
              </div>
            </div>

            <div v-if="filteredNews.length === 0" key="empty" class="py-20 text-center text-slate-400">
              <svg class="mx-auto mb-4 h-12 w-12 opacity-50" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.5" d="M9.172 16.172a4 4 0 015.656 0M9 10h.01M15 10h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" /></svg>
              <p class="font-bold">没有找到匹配的动态内容</p>
            </div>
          </TransitionGroup>
        </div>
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { useNovaClaw } from '../composables/useNovaClaw'
import { resolveResearcherApiUrl } from '../services/researcherApiService'

const router = useRouter()
const { setContext, summon } = useNovaClaw()

// ==========================================
// 🌟 数据状态
// ==========================================
const allNews = ref([])
const isLoading = ref(false)
const searchQuery = ref('')
const activeCategory = ref('全部动态')
const sortBy = ref('latest')
const categories = ['全部动态', '开源大模型', '核心算法', '具身智能', '行业趋势', '计算机视觉']

// ==========================================
// 🌟 从后端拉取全量新闻
// ==========================================
const fetchAllNews = async () => {
  isLoading.value = true
  try {
    const { data } = await axios.get(resolveResearcherApiUrl('feeds/all'))
    allNews.value = data
  } catch (err) {
    console.error('[Nekova] 新闻列表加载失败：', err)
  } finally {
    isLoading.value = false
  }
}

onMounted(() => {
  setContext('我正在浏览最新的 AI 学术前沿动态大厅。')
  fetchAllNews()
})
onUnmounted(() => setContext(''))

// ==========================================
// 🌟 前端过滤 + 排序（零延迟响应）
// ==========================================
const filteredNews = computed(() => {
  let result = allNews.value
  if (activeCategory.value !== '全部动态') {
    result = result.filter(n => n.tag === activeCategory.value)
  }
  if (searchQuery.value.trim()) {
    const kw = searchQuery.value.toLowerCase()
    result = result.filter(n =>
      n.title.toLowerCase().includes(kw) ||
      n.desc.toLowerCase().includes(kw) ||
      n.tag.toLowerCase().includes(kw)
    )
  }
  return [...result].sort((a, b) =>
    sortBy.value === 'hottest' ? b.heat - a.heat : b.timestamp - a.timestamp
  )
})

const callNovaClaw = (news) => {
  const prompt = `请帮我阅读这篇最新学术动态，并用 100 字以内的精炼中文，提炼出它的核心突破点：\n\n标题：${news.title}\n摘要：${news.desc}`
  summon(prompt, `我正在重点关注【${news.tag}】领域的新闻。`)
}
</script>