<template>
  <div class="min-h-screen w-full bg-slate-50 dark:bg-[#0B1120]">
    <div class="mx-auto max-w-3xl px-6 pb-24 pt-28">

      <!-- 返回按钮 -->
      <button 
        @click="router.back()"
        class="mb-10 flex items-center gap-2 text-sm font-bold text-slate-500 transition hover:text-indigo-600 dark:text-slate-400 dark:hover:text-teal-400"
      >
        <div class="flex h-8 w-8 items-center justify-center rounded-full bg-slate-100 dark:bg-slate-800">
          <svg class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2.5" d="M10 19l-7-7m0 0l7-7m-7 7h18" /></svg>
        </div>
        返回动态列表
      </button>

      <!-- 🔄 加载中 -->
      <div v-if="isLoading" class="flex items-center justify-center py-32">
        <div class="w-8 h-8 rounded-full border-4 border-indigo-200 border-t-indigo-600 animate-spin"></div>
      </div>

      <!-- 🔴 404 -->
      <div v-else-if="!news" class="py-32 text-center text-slate-400">
        <p class="text-lg font-bold">新闻不存在或已被移除</p>
      </div>

      <!-- ✅ 详情内容 -->
      <article v-else>
        <!-- 元信息 -->
        <div class="mb-6 flex items-center gap-3">
          <span class="rounded-lg bg-indigo-50 px-3 py-1 text-xs font-black text-indigo-700 dark:bg-teal-900/30 dark:text-teal-400">
            {{ news.tag }}
          </span>
          <span class="text-sm text-slate-400">{{ news.time }}</span>
          <div v-if="news.heat > 80" class="ml-auto flex items-center gap-1 text-xs font-bold text-rose-500">
            <svg class="h-3 w-3" fill="currentColor" viewBox="0 0 20 20"><path fill-rule="evenodd" d="M12.395 2.553a1 1 0 00-1.45-.385c-.345.23-.614.558-.822.88-.214.33-.403.713-.57 1.116-.334.804-.614 1.768-.84 2.734a31.365 31.365 0 00-.613 3.58 2.64 2.64 0 01-.945-1.067c-.328-.68-.398-1.534-.398-2.654A1 1 0 005.05 6.05 6.981 6.981 0 003 11a7 7 0 1011.95-4.95c-.592-.591-.98-1.245-1.18-1.805a3.178 3.178 0 01-.067-.282v-.004z" clip-rule="evenodd"/></svg>
            {{ news.heat }} 热度
          </div>
        </div>

        <!-- 标题区域：中文主标题 + 英文副标题 -->
        <h1 class="mb-3 text-3xl font-extrabold leading-tight tracking-tight text-slate-900 dark:text-white sm:text-4xl">
          {{ news.title }}
        </h1>
        <!-- 🌟 有英文原标题时显示为副标题 -->
        <p v-if="news.title_origin && news.title_origin !== news.title"
          class="mb-6 font-mono text-sm text-slate-400 dark:text-slate-500">
          {{ news.title_origin }}
        </p>

        <!-- 正文摘要 -->
        <div class="mb-10 rounded-2xl border border-slate-200 bg-white p-8 dark:border-slate-800 dark:bg-[#0F172A]">
          <p class="text-base leading-8 text-slate-700 dark:text-slate-300">{{ news.desc }}</p>
        </div>

        <!-- 🌟 底部操作区 -->
        <div class="flex flex-wrap items-center gap-4">
          <!-- 查看原文：核心功能 -->
          <a
            v-if="news.url"
            :href="news.url"
            target="_blank"
            rel="noopener noreferrer"
            class="inline-flex items-center gap-2 rounded-xl bg-slate-900 px-6 py-3 text-sm font-bold text-white transition hover:bg-indigo-600 dark:bg-teal-600 dark:hover:bg-teal-500"
          >
            <svg class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 6H6a2 2 0 00-2 2v10a2 2 0 002 2h10a2 2 0 002-2v-4M14 4h6m0 0v6m0-6L10 14"/>
            </svg>
            <!-- 🌟 动态显示真实来源名 -->
            查看原文（{{ news.source_name || '原文链接' }}）
          </a>

          <!-- NovaClaw AI 分析 -->
          <button
            @click="callNovaClaw"
            class="inline-flex items-center gap-2 rounded-xl border border-indigo-100 bg-indigo-50 px-6 py-3 text-sm font-bold text-indigo-700 transition hover:bg-indigo-100 dark:border-teal-900/30 dark:bg-teal-900/20 dark:text-teal-400"
          >
            ✨ 让 GlacierClaw 深度分析
          </button>
        </div>
      </article>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import axios from 'axios'
import { useNovaClaw } from '../composables/useNovaClaw'
import {resolveResearcherApiUrl} from "../services/researcherApiService.js";

const router = useRouter()
const route = useRoute()
const { summon } = useNovaClaw()

const news = ref(null)
const isLoading = ref(false)

onMounted(async () => {
  isLoading.value = true
  try {
    const { data } = await axios.get(resolveResearcherApiUrl(`/feeds/${route.params.id}`))
    news.value = data
  } catch {
    news.value = null
  } finally {
    isLoading.value = false
  }
})

const callNovaClaw = () => {
  if (!news.value) return
  summon(
    `请对以下学术动态进行深度分析，提炼核心突破点、潜在影响与值得关注的技术细节：\n\n标题：${news.value.title}\n摘要：${news.value.desc}`,
    `用户正在阅读【${news.value.tag}】领域的详情页。`
  )
}
</script>