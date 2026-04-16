<template>
  <!-- 移动端：横向滑动轨道 / 桌面端：四列网格 -->
  <div class="relative">

    <!-- 📱 移动端横滑容器 -->
    <div class="flex gap-5 overflow-x-auto pb-4 snap-x snap-mandatory scrollbar-hide md:hidden">
      <div
        v-for="(paper, index) in papers"
        :key="paper.id"
        @click="$emit('open-paper', paper.id)"
        @mousemove="onMouseMove($event, index)"
        @mouseleave="onMouseLeave(index)"
        class="paper-card group relative flex h-[320px] w-[280px] shrink-0 snap-center cursor-pointer flex-col justify-between overflow-hidden rounded-3xl border border-slate-200 bg-white p-7 shadow-sm"
        :class="cardVisible[index] ? 'card-entered' : 'card-hidden'"
        :style="[getTiltStyle(index), !isEntranceDone ? { transitionDelay: `${index * 80}ms` } : {}]"
      >
        <!-- 移动端卡片内容（替代未注册的 CardContent 组件） -->
        <div class="relative z-10">
          <div class="mb-5 flex flex-wrap gap-2">
            <span class="rounded-full border border-indigo-100 bg-indigo-50 px-3 py-1 text-xs font-bold tracking-wider text-indigo-700">{{ paper.domain }}</span>
            <span class="rounded-full border border-slate-100 bg-slate-50 px-3 py-1 text-xs font-bold tracking-wider text-slate-600">{{ paper.year }}</span>
          </div>
          <h3 class="mb-3 text-xl font-extrabold leading-snug tracking-tight text-slate-900">{{ paper.title }}</h3>
          <p class="line-clamp-3 font-mono text-sm font-medium leading-relaxed text-slate-500">{{ paper.originTitle }}</p>
        </div>

        <div class="relative z-10 mt-auto flex items-center justify-between border-t border-slate-100 pt-5">
          <span class="text-sm font-bold text-slate-400">进入深度拆解</span>
          <div class="flex h-9 w-9 items-center justify-center rounded-full bg-slate-50 text-slate-400">
            <svg class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M14 5l7 7m0 0l7-7m-7 7h18" /></svg>
          </div>
        </div>
      </div>
    </div>

    <!-- 🖥️ 桌面端网格 -->
    <div class="hidden md:grid grid-cols-2 gap-6 lg:grid-cols-3 xl:grid-cols-4">
      <div
        v-for="(paper, index) in papers"
        :key="paper.id"
        @click="$emit('open-paper', paper.id)"
        @mousemove="onMouseMove($event, index)"
        @mouseleave="onMouseLeave(index)"
        class="paper-card group relative flex h-[340px] w-full cursor-pointer flex-col justify-between overflow-hidden rounded-3xl border border-slate-200 bg-white p-8 shadow-sm hover:border-indigo-300 hover:shadow-2xl hover:shadow-indigo-500/10 dark:border-slate-800 dark:bg-slate-900 dark:hover:border-teal-500/50 dark:hover:shadow-teal-500/10"
        :class="cardVisible[index] ? 'card-entered' : 'card-hidden'"
        :style="[getTiltStyle(index), !isEntranceDone ? { transitionDelay: `${index * 80}ms` } : {}]"
      >
        <!-- 背景装饰圆 -->
        <div class="absolute -right-16 -top-16 h-48 w-48 rounded-full bg-slate-50 transition-transform duration-700 ease-out group-hover:scale-[2] dark:bg-slate-800/40"></div>

        <!-- 光晕跟随 -->
        <div
          class="pointer-events-none absolute inset-0 rounded-3xl opacity-0 transition-opacity duration-300 group-hover:opacity-100"
          :style="getGlowStyle(index)"
        ></div>

        <!-- 内容 -->
        <div class="relative z-10">
          <div class="mb-6 flex flex-wrap gap-2">
            <span class="rounded-full border border-indigo-100 bg-indigo-50 px-3 py-1 text-xs font-bold tracking-wider text-indigo-700 dark:border-teal-900/30 dark:bg-teal-900/20 dark:text-teal-400">{{ paper.domain }}</span>
            <span class="rounded-full border border-slate-100 bg-slate-50 px-3 py-1 text-xs font-bold tracking-wider text-slate-600 dark:border-slate-700 dark:bg-slate-800/80 dark:text-slate-400">{{ paper.year }}</span>
          </div>
          <h3 class="mb-3 text-2xl font-extrabold leading-snug tracking-tight text-slate-900 dark:text-slate-100">{{ paper.title }}</h3>
          <p class="line-clamp-2 font-mono text-sm font-medium leading-relaxed text-slate-500 dark:text-slate-400">{{ paper.originTitle }}</p>
        </div>

        <!-- 底部 -->
        <div class="relative z-10 mt-auto flex items-center justify-between border-t border-slate-100 pt-6 transition-colors duration-300 group-hover:border-indigo-100 dark:border-slate-800 dark:group-hover:border-teal-900/30">
          <span class="text-sm font-bold text-slate-400 transition-colors duration-300 group-hover:text-indigo-600 dark:text-slate-500 dark:group-hover:text-teal-400">进入深度拆解</span>
          <div class="flex h-10 w-10 items-center justify-center rounded-full bg-slate-50 text-slate-400 transition-all duration-300 group-hover:bg-indigo-600 group-hover:text-white dark:bg-slate-800 dark:text-slate-500 dark:group-hover:bg-teal-500 dark:group-hover:text-white">
            <svg class="h-5 w-5 transition-transform duration-300 group-hover:translate-x-1" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M14 5l7 7m0 0l7-7m-7 7h18" /></svg>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, onBeforeUnmount } from 'vue'

const props = defineProps({ papers: { type: Array, required: true } })
defineEmits(['open-paper'])

// ==========================================
// 🌟 进场动画：当 papers 变化时都重新触发
// ==========================================
const cardVisible = ref([])
const isEntranceDone = ref(false)
const entranceTimers = []

const clearEntranceTimers = () => {
  entranceTimers.forEach((id) => clearTimeout(id))
  entranceTimers.length = 0
}

const runEntranceAnimation = (papers) => {
  clearEntranceTimers()
  isEntranceDone.value = false
  cardVisible.value = papers.map(() => false)

  papers.forEach((_, i) => {
    const timer = setTimeout(() => {
      cardVisible.value[i] = true
    }, 100 + i * 90)
    entranceTimers.push(timer)
  })

  const doneTimer = setTimeout(() => {
    isEntranceDone.value = true
  }, 100 + papers.length * 90 + 600)
  entranceTimers.push(doneTimer)
}

watch(
  () => props.papers,
  (papers) => runEntranceAnimation(Array.isArray(papers) ? papers : []),
  { immediate: true }
)

onBeforeUnmount(() => {
  clearEntranceTimers()
})

// ==========================================
// 🌟 3D Tilt
// ==========================================
const tiltStates = ref({})

const onMouseMove = (e, index) => {
  const rect  = e.currentTarget.getBoundingClientRect()
  const dx    = e.clientX - (rect.left + rect.width  / 2)
  const dy    = e.clientY - (rect.top  + rect.height / 2)
  const rotY  =  (dx / (rect.width  / 2)) * 12
  const rotX  = -(dy / (rect.height / 2)) * 12
  const mouseX = ((e.clientX - rect.left) / rect.width)  * 100
  const mouseY = ((e.clientY - rect.top)  / rect.height) * 100
  tiltStates.value[index] = { rotX, rotY, mouseX, mouseY }
}

const onMouseLeave = (index) => {
  tiltStates.value[index] = { rotX: 0, rotY: 0, mouseX: 50, mouseY: 50 }
  setTimeout(() => delete tiltStates.value[index], 400)
}

const getTiltStyle = (index) => {
  const s = tiltStates.value[index]
  if (!s) return { transform: 'perspective(1000px) rotateX(0deg) rotateY(0deg) scale(1)', transition: 'transform 0.5s cubic-bezier(0.16,1,0.3,1)' }
  return { transform: `perspective(1000px) rotateX(${s.rotX}deg) rotateY(${s.rotY}deg) scale(1.02)`, transition: 'transform 0.08s linear' }
}

const getGlowStyle = (index) => {
  const s = tiltStates.value[index]
  return { background: `radial-gradient(circle at ${s?.mouseX ?? 50}% ${s?.mouseY ?? 50}%, rgba(99,102,241,0.12) 0%, transparent 65%)` }
}
</script>

<style scoped>
.card-hidden {
  opacity: 0;
  transform: translateY(28px) scale(0.96);
}
.card-entered {
  opacity: 1;
  transform: translateY(0) scale(1);
  transition: opacity 0.55s cubic-bezier(0.16, 1, 0.3, 1),
              transform 0.55s cubic-bezier(0.16, 1, 0.3, 1);
}

.scrollbar-hide::-webkit-scrollbar { display: none; }
.scrollbar-hide { -ms-overflow-style: none; scrollbar-width: none; }
</style>