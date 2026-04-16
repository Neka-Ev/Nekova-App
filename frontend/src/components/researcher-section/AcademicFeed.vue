<template>
  <div class="grid grid-cols-1 gap-12 lg:grid-cols-12">
    
    <!-- 左侧：最新学术速递 -->
    <div class="lg:col-span-7">
      <div class="mb-6 flex items-end justify-between border-b border-slate-200 pb-4 dark:border-slate-800">
        <h3 class="text-xl font-bold tracking-tight text-slate-800 dark:text-slate-100">最新学术速递</h3>
        <button @click="router.push('/news-feed')" class="text-sm font-bold text-indigo-600 transition hover:text-indigo-700 dark:text-teal-400 dark:hover:text-teal-300">
          查看全部动态 &rarr;
        </button>
      </div>

      <!-- 🔄 新闻加载中 -->
      <div v-if="newsLoading" class="flex items-center justify-center py-16">
        <div class="w-6 h-6 rounded-full border-4 border-indigo-200 border-t-indigo-600 animate-spin dark:border-teal-800 dark:border-t-teal-400"></div>
        <span class="ml-3 text-sm text-slate-400">正在拉取最新动态...</span>
      </div>

      <!-- 🔴 新闻加载失败 -->
      <div v-else-if="newsError" class="flex flex-col items-center gap-3 py-16">
        <p class="text-sm text-red-400">{{ newsError }}</p>
        <button @click="fetchFeeds" class="rounded-xl bg-indigo-50 px-4 py-2 text-sm text-indigo-600 hover:bg-indigo-100 transition-colors dark:bg-indigo-950 dark:text-indigo-400">重新加载</button>
      </div>

      <!-- ✅ 新闻列表 -->
      <div v-else class="flex flex-col gap-5">
        <div 
          v-for="news in newsList" :key="news.id"
          class="group flex cursor-pointer gap-5 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm transition-all duration-300 hover:-translate-y-1 hover:border-indigo-200 hover:shadow-md dark:border-slate-800 dark:bg-slate-900/50 dark:hover:border-teal-900/50"
          @click="router.push(`/news/${news.id}`)"
        >
          <div class="flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl transition-colors duration-300"
               :class="[news.icon_bg_class, news.icon_color_class]"
               v-html="iconMap[news.icon_type] || iconMap['chip']">
          </div>
          <div class="flex-1">
            <div class="mb-2 flex items-center gap-3">
              <span class="text-xs font-black uppercase tracking-wider text-slate-400 dark:text-slate-500">{{ news.tag }}</span>
              <span class="h-1 w-1 rounded-full bg-slate-300 dark:bg-slate-600"></span>
              <span class="text-xs font-medium text-slate-400 dark:text-slate-500">{{ news.time }}</span>
            </div>
            <h4 class="mb-2 text-lg font-bold text-slate-900 transition-colors group-hover:text-indigo-600 dark:text-slate-100 dark:group-hover:text-teal-400">
              {{ news.title }}
            </h4>
            <p class="text-sm leading-relaxed text-slate-600 dark:text-slate-400">{{ news.desc }}</p>
          </div>
        </div>
      </div>
    </div>

    <!-- 右侧：基准挑战榜单 -->
    <div class="lg:col-span-5">
      <div class="mb-6 flex items-end justify-between border-b border-slate-200 pb-4 dark:border-slate-800">
        <h3 class="text-xl font-bold tracking-tight text-slate-800 dark:text-slate-100">基准挑战榜单</h3>
        <span class="text-sm font-medium text-slate-400 dark:text-slate-500">本周排名</span>
      </div>

      <div class="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm dark:border-slate-800 dark:bg-[#0F172A]">
        <!-- 榜单头部 -->
        <div class="border-b border-slate-100 bg-slate-50/50 px-6 py-5 dark:border-slate-800/80 dark:bg-slate-900/30">
          <div class="mb-1 flex items-center gap-3">
            <span class="rounded bg-indigo-100 px-2 py-0.5 text-xs font-bold text-indigo-700 dark:bg-teal-900/40 dark:text-teal-400">开源趋势</span>
            <span class="text-xs font-medium text-slate-500">Hugging Face 官方直连</span>
          </div>
          <h4 class="text-lg font-bold text-slate-800 dark:text-slate-200">全球开源大模型下载榜</h4>
        </div>

        <!-- 排行列表 -->
        <div class="flex flex-col p-2">
          <!-- 🌟 修复：绑定 @click="openLink(user.url)" 实现点击跳转 -->
          <div 
            v-for="(user, index) in leaderboard" :key="user.id"
            @click="openLink(user.url)"
            class="group flex cursor-pointer items-center gap-4 rounded-xl p-4 transition hover:bg-slate-50 dark:hover:bg-slate-800/50"
          >
            <!-- 排名数字 -->
            <div class="flex h-8 w-8 shrink-0 items-center justify-center rounded-full font-sans text-sm font-black"
                 :class="index === 0 ? 'bg-amber-100 text-amber-600' : (index === 1 ? 'bg-slate-200 text-slate-600' : (index === 2 ? 'bg-orange-100 text-orange-700' : 'text-slate-400'))">
              {{ index + 1 }}
            </div>
            
            <div class="flex-1">
              <div class="mb-1.5 flex items-center justify-between">
                <!-- 模型名称：Hover时加上下划线和主色调 -->
                <span class="text-sm font-bold text-slate-700 transition-colors group-hover:text-indigo-600 group-hover:underline dark:text-slate-200 dark:group-hover:text-teal-400">
                  {{ user.name }}
                </span>
                <!-- 下载量：增加小火苗图标 -->
                <div class="flex items-center gap-1 font-mono text-sm font-bold text-orange-500">
                  <svg class="h-3.5 w-3.5" fill="currentColor" viewBox="0 0 20 20"><path fill-rule="evenodd" d="M12.395 2.553a1 1 0 00-1.45-.385c-.345.23-.614.558-.822.88-.214.33-.403.713-.57 1.116-.334.804-.614 1.768-.84 2.734a31.365 31.365 0 00-.613 3.58 2.64 2.64 0 01-.945-1.067c-.328-.68-.398-1.534-.398-2.654A1 1 0 005.05 6.05 6.981 6.981 0 003 11a7 7 0 1011.95-4.95c-.592-.591-.98-1.245-1.18-1.805a3.178 3.178 0 01-.067-.282v-.004z" clip-rule="evenodd"/></svg>
                  {{ user.score }}
                </div>
              </div>
              <!-- 进度条 -->
              <div class="h-1.5 w-full overflow-hidden rounded-full bg-slate-100 dark:bg-slate-800">
                <div class="h-full rounded-full transition-all duration-1000" 
                     :class="index === 0 ? 'bg-indigo-500 dark:bg-teal-400' : 'bg-slate-300 dark:bg-slate-600'"
                     :style="`width: ${user.percent}%`"></div>
              </div>
            </div>
          </div>
        </div>
        
        <!-- 🌟 修复：跳转至 Hugging Face 完整榜单 -->
        <div class="flex items-center justify-between border-t border-slate-100 bg-slate-50/50 px-6 py-4 dark:border-slate-800 dark:bg-slate-800/30">
          <span class="text-xs font-medium text-slate-500 dark:text-slate-400">更新于: 今天 09:00</span>
          <button @click="openLink('https://huggingface.co/models?pipeline_tag=text-generation&sort=downloads')" class="group flex items-center gap-1 text-sm font-bold text-indigo-600 transition hover:text-indigo-700 dark:text-teal-400 dark:hover:text-teal-300">
            查看完整榜单
            <svg class="h-4 w-4 transition-transform group-hover:translate-x-1" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M14 5l7 7m0 0l7-7m-7 7h18" /></svg>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import { resolveResearcherApiUrl } from '../../services/researcherApiService'
import { useNovaClaw } from '../../composables/useNovaClaw'

const router = useRouter()
const { summon } = useNovaClaw()

const openLink = (url) => {
  if (url) window.open(url, '_blank')
}

// 🌟 图标映射表：后端只传 icon_type 字符串，前端负责渲染 SVG
const iconMap = {
  box: `<svg fill="none" viewBox="0 0 24 24" stroke="currentColor" class="h-6 w-6"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" /></svg>`,
  lightning: `<svg fill="none" viewBox="0 0 24 24" stroke="currentColor" class="h-6 w-6"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M13 10V3L4 14h7v7l9-11h-7z" /></svg>`,
  globe: `<svg fill="none" viewBox="0 0 24 24" stroke="currentColor" class="h-6 w-6"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 12a9 9 0 01-9 9m9-9a9 9 0 00-9-9m9 9H3m9 9a9 9 0 01-9-9m9 9c1.657 0 3-4.03 3-9s-1.343-9-3-9m0 18c-1.657 0-3-4.03-3-9s1.343-9 3-9m-9 9a9 9 0 019-9" /></svg>`,
  chip: `<svg fill="none" viewBox="0 0 24 24" stroke="currentColor" class="h-6 w-6"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 3v2m6-2v2M9 19v2m6-2v2M5 9H3m2 6H3m18-6h-2m2 6h-2M7 19h10a2 2 0 002-2V7a2 2 0 00-2-2H7a2 2 0 00-2 2v10a2 2 0 002 2zM9 9h6v6H9V9z" /></svg>`,
}

// ==========================================
// 🌟 新闻动态：状态 + 请求
// ==========================================
const newsList = ref([])
const newsLoading = ref(false)
const newsError = ref(null)

const fetchFeeds = async () => {
  newsLoading.value = true
  newsError.value = null
  try {
    const { data } = await axios.get(resolveResearcherApiUrl('feeds'))
    newsList.value = data
  } catch (err) {
    newsError.value = err.response?.data?.detail || '动态加载失败，请检查后端服务'
  } finally {
    newsLoading.value = false
  }
}

// ==========================================
// 🌟 排行榜单：状态 + 请求
// ==========================================
const leaderboard = ref([])
const boardLoading = ref(false)

const fetchLeaderboard = async () => {
  try {
    // 假设你的 Python 后端跑在 8000 端口
    // 默认走同源 /api/researcher；如需独立域名可用 VITE_RESEARCHER_API_ORIGIN 覆盖
    const response = await axios.get(resolveResearcherApiUrl('leaderboard'))
    if (response.data && response.data.length > 0) {
      leaderboard.value = response.data
    }
  } catch (error) {
    console.error("榜单获取失败，可能是后端未启动或跨域问题", error)
    // 如果后端没开，注入兜底数据防白屏
    leaderboard.value =[
      { id: 1, name: 'Llama-3-8B-Instruct', score: '2.4M', percent: 100, url: 'https://huggingface.co/meta-llama/Meta-Llama-3-8B-Instruct' },
      { id: 2, name: 'Qwen2.5-7B', score: '1.8M', percent: 75, url: 'https://huggingface.co/Qwen/Qwen2.5-7B' },
      { id: 3, name: 'DeepSeek-R1', score: '1.5M', percent: 62.5, url: 'https://huggingface.co/deepseek-ai/DeepSeek-R1' },
      { id: 4, name: 'Mistral-7B-v0.3', score: '1.2M', percent: 50, url: 'https://huggingface.co/mistralai/Mistral-7B-Instruct-v0.3' },
    ]
  }
}

// ==========================================
// 🌟 涟漪点击效果
// ==========================================
const handleNewsClick = (event, news) => {
  // 创建涟漪
  const host   = event.currentTarget
  const old    = host.querySelector('.ripple-span')
  if (old) old.remove()

  const span   = document.createElement('span')
  const size   = Math.max(host.offsetWidth, host.offsetHeight)
  const rect   = host.getBoundingClientRect()
  span.classList.add('ripple-span')
  span.style.cssText = `
    width: ${size}px; height: ${size}px;
    left: ${event.clientX - rect.left - size / 2}px;
    top:  ${event.clientY - rect.top  - size / 2}px;
  `
  host.appendChild(span)
  setTimeout(() => span.remove(), 600)

  // 跳转
  router.push(`/news/${news.id}`)
}

// ==========================================
// 🚀 挂载后同时发起两个请求，互不阻塞
// ==========================================
onMounted(() => {
  fetchFeeds()
  fetchLeaderboard()
})

const callNovaClaw = (news) => {
  const prompt = `你现在是我的顶级科研助理。请帮我阅读以下这篇最新学术动态，并用 100 字以内的精炼中文提炼其核心突破点：\n\n标题：${news.title}\n摘要：${news.desc}`
  summon(prompt, `[系统环境：用户正在关注 ${news.tag} 领域的最新动态。]`)
}
</script>

<style scoped>
/* 🌟 涟漪核心样式 */
.ripple-host { position: relative; }

.ripple-span {
  position: absolute;
  border-radius: 50%;
  background: rgba(99, 102, 241, 0.15);
  transform: scale(0);
  animation: ripple-expand 0.6s cubic-bezier(0.25, 0.46, 0.45, 0.94) forwards;
  pointer-events: none;
  z-index: 0;
}

@keyframes ripple-expand {
  to { transform: scale(2.5); opacity: 0; }
}
</style>