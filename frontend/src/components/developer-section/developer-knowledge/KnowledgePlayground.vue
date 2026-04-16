<template>
  <section class="relative isolate min-h-screen px-2 pb-8 pt-20 text-slate-800 dark:text-slate-100 md:px-3">
  <div
        class="pointer-events-none absolute inset-0 z-0 bg-[radial-gradient(circle_at_15%_5%,rgba(56,189,248,.18),transparent_40%),radial-gradient(circle_at_85%_0%,rgba(168,85,247,.14),transparent_38%)] dark:bg-[radial-gradient(circle_at_15%_5%,rgba(34,211,238,.15),transparent_40%),radial-gradient(circle_at_85%_0%,rgba(167,139,250,.2),transparent_35%)]"
    />

    <main class="relative z-10 mx-auto max-w-[1180px] space-y-5">
      <header class="rounded-2xl border border-slate-200/85 bg-white/85 p-4 shadow-[0_14px_30px_rgba(30,41,59,0.08)] dark:border-slate-700/80 dark:bg-slate-900/80 dark:shadow-[0_0_24px_rgba(15,23,42,0.35)]">
        <div class="flex flex-wrap items-center justify-between gap-2">
          <p class="text-xs uppercase tracking-wider text-violet-600 dark:text-violet-300">Knowledge Playground</p>
          <button
            type="button"
            class="inline-flex items-center gap-1 rounded-full border border-slate-300/80 bg-white/80 px-3 py-1 text-xs font-medium text-slate-700 transition hover:-translate-y-0.5 hover:bg-slate-100 dark:border-slate-600/80 dark:bg-slate-900/70 dark:text-slate-200 dark:hover:bg-slate-800"
            @click="goDashboard"
          >
            <span aria-hidden="true">←</span>
            返回 Dashboard
          </button>
        </div>
        <h1 class="mt-1 text-2xl font-bold text-slate-900 dark:text-slate-100">{{ config.title }}</h1>
        <p class="mt-2 text-sm text-slate-600 dark:text-slate-300">{{ config.description }}</p>
        <div class="mt-3 flex flex-wrap items-center gap-2 text-[11px]">
          <span class="rounded-full border border-violet-300/60 bg-violet-100/80 px-2.5 py-1 text-violet-700 dark:border-violet-400/35 dark:bg-violet-500/10 dark:text-violet-200">
            总题数 {{ totalQuestionCount }}
          </span>
          <span
            v-for="item in questionTypeSummary"
            :key="item.type"
            class="rounded-full border border-cyan-300/50 bg-cyan-100/75 px-2.5 py-1 text-cyan-700 dark:border-cyan-400/30 dark:bg-cyan-500/10 dark:text-cyan-200"
          >
            {{ item.label }} {{ item.count }}
          </span>
        </div>
        <div v-if="rewardSummary" class="reward-shine mt-3 rounded-xl border border-amber-300/70 bg-gradient-to-r from-amber-50 via-yellow-50 to-amber-50 p-3 dark:border-amber-400/35 dark:from-amber-500/10 dark:via-yellow-500/10 dark:to-amber-500/10">
          <p class="text-sm font-semibold text-amber-700 dark:text-amber-200">评分结果 · +{{ rewardSummary.requestedXp }} XP</p>
          <p class="mt-1 text-xs text-amber-700/90 dark:text-amber-200/90">实际发放：+{{ rewardSummary.actualXp }} XP</p>
          <div class="mt-2 grid grid-cols-2 gap-2 sm:grid-cols-4">
            <div v-for="ability in rewardAbilities" :key="ability.key" class="rounded-lg border border-amber-300/55 bg-white/75 px-2 py-1.5 text-[11px] text-amber-700 dark:border-amber-400/35 dark:bg-slate-900/45 dark:text-amber-200">
              <p class="font-semibold uppercase tracking-wide">{{ ability.label }}</p>
              <p class="mt-0.5">+{{ ability.value }}</p>
            </div>
          </div>
        </div>
      </header>

      <section class="grid gap-5 lg:h-[calc(100vh-24rem)] lg:items-stretch lg:grid-cols-[minmax(0,2.1fr)_minmax(300px,1fr)]">
        <div class="min-w-0 space-y-3 lg:flex lg:h-full lg:flex-col">
          <div class="lg:min-h-0 lg:flex-1 lg:overflow-auto lg:pr-1">
            <KnowledgeQuestionCard
              v-if="currentQuestion"
              :question="currentQuestion"
              :value="questionValues[currentQuestion.id]"
              :review="reviewByQuestionId[currentQuestion.id]"
              :submitted="submitted"
              :is-active="!submitted"
              :loading="sessionLoading"
              @update-value="updateQuestionValue(currentQuestion.id, $event)"
            />
          </div>

          <div v-if="questions.length" class="flex items-center justify-between gap-2 rounded-xl border border-slate-200/80 bg-white/85 p-3 dark:border-slate-700/70 dark:bg-slate-900/80">
            <button
              type="button"
              class="rounded-lg border border-slate-300 px-3 py-1.5 text-xs text-slate-600 transition hover:bg-slate-100 disabled:cursor-not-allowed disabled:opacity-50 dark:border-slate-600 dark:text-slate-200 dark:hover:bg-slate-700/60"
              :disabled="state.currentIndex === 0 || sessionLoading"
              @click="goPrevQuestion"
            >
              上一题
            </button>
            <p class="text-xs text-slate-500 dark:text-slate-400">{{ state.currentIndex + 1 }} / {{ questions.length }}</p>
            <button
              type="button"
              class="rounded-lg bg-gradient-to-r from-violet-500 to-cyan-500 px-3 py-1.5 text-xs font-semibold text-white transition hover:-translate-y-0.5 disabled:cursor-not-allowed disabled:opacity-50"
              :disabled="sessionLoading || (submitted && isLastQuestion)"
              @click="handleNextOrSubmit"
            >
              {{ submitted ? '下一题' : (isLastQuestion ? (sessionLoading ? '评估中...' : '提交评估') : '下一题') }}
            </button>
          </div>
        </div>

        <aside class="space-y-3 rounded-2xl border border-slate-200/85 bg-white/85 p-4 shadow-[0_12px_24px_rgba(30,41,59,0.08)] dark:border-slate-700/80 dark:bg-slate-900/80 dark:shadow-[0_0_24px_rgba(15,23,42,0.35)] lg:flex lg:h-full lg:flex-col">
          <h2 class="text-sm font-semibold">{{ submitted ? '通过进度' : '训练进度' }}</h2>
          <div class="h-2 rounded-full bg-slate-200/90 dark:bg-slate-700/80">
            <div
                class="h-full rounded-full bg-gradient-to-r from-violet-500 via-cyan-500 to-emerald-400 transition-all duration-500"
                :style="{ width: `${progressPercent}%` }"
            />
          </div>
          <p class="text-xs text-slate-500 dark:text-slate-400">{{ progressDisplayCount }}/{{ questions.length }} {{ submitted ? '已通过' : '已作答' }}</p>

          <div class="max-h-[180px] space-y-2 overflow-auto pr-1 lg:min-h-0 lg:flex-1 lg:max-h-[28vh] lg:pr-1">
            <button
                v-for="question in questions"
                :key="question.id"
                type="button"
                :ref="(el) => registerTimelineItemRef(question.id, el)"
                class="w-full rounded-lg border px-3 py-2 text-left text-xs transition"
                :class="timelineClass(question.status, Number(question.id) === Number(currentQuestion?.id))"
                :disabled="sessionLoading"
                @click="jumpToQuestion(question.id)"
            >
              Q{{ question.id }} · {{ question.title }}
            </button>
          </div>

          <p class="rounded-lg border px-3 py-2 text-xs" :class="statusMessageClass">
            {{ statusMessage }}
          </p>

          <article
            v-if="activeEvaluation"
            class="space-y-2 rounded-lg border border-violet-200 bg-violet-50/70 px-3 py-2 text-xs text-violet-800 dark:border-violet-400/30 dark:bg-violet-500/10 dark:text-violet-200"
          >
            <p class="font-semibold">评估结果（Q{{ activeEvaluation.questionId }}）</p>
            <p>Score: {{ Math.round((activeEvaluation.score || 0) * 100) }} / 100</p>
            <p>{{ activeEvaluation.feedback }}</p>
          </article>
        </aside>
      </section>
    </main>
  </section>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import KnowledgeQuestionCard from './KnowledgeQuestionCard.vue'
import {
  loadKnowledgeConfigFromApi,
  loadKnowledgeSessionDetailFromApi,
  submitKnowledgeAnswerToApi,
  submitKnowledgeSessionToApi,
} from '../../../services/developerKnowledgeService'

const props = defineProps({
  knowledgeId: {
    type: [String, Number],
    required: true,
  },
})

const router = useRouter()

const config = reactive({
  id: '',
  title: '知识训练副本（占位）',
  description: '等待 Agent 生成题目配置。',
  source: {
    type: 'none',
    files: [],
    documents: {},
  },
})

const state = reactive({
  currentIndex: 0,
  questions: [],
  questionValues: {},
  sessionLoading: false,
  submitted: false,
  statusMessage: '按顺序完成当前题目。',
  reviewByQuestionId: {},
  rewardSummary: null,
})

const timelineItemRefMap = ref({})

const questions = computed(() => state.questions)
const questionValues = computed(() => state.questionValues)
const sessionLoading = computed(() => state.sessionLoading)
const statusMessage = computed(() => state.statusMessage)
const reviewByQuestionId = computed(() => state.reviewByQuestionId)
const rewardSummary = computed(() => state.rewardSummary)
const submitted = computed(() => state.submitted)
const activeEvaluation = computed(() => {
  const questionId = Number(currentQuestion.value?.id)
  if (!questionId) {
    return null
  }
  return state.reviewByQuestionId?.[questionId] || null
})

const currentQuestion = computed(() => state.questions[state.currentIndex] || null)
const completedCount = computed(() => state.questions.filter((item) => item.status === 'completed').length)
const answeredCount = computed(() => state.questions.filter((item) => hasAnswerForQuestion(item)).length)
const isLastQuestion = computed(() => state.currentIndex >= state.questions.length - 1)
const progressDisplayCount = computed(() => (state.submitted ? completedCount.value : answeredCount.value))
const progressPercent = computed(() => {
  if (!state.questions.length) {
    return 0
  }
  return Math.round((progressDisplayCount.value / state.questions.length) * 100)
})

const totalQuestionCount = computed(() => state.questions.length)

const questionTypeSummary = computed(() => {
  const labelMap = {
    choice: '选择题',
    ordering: '排序题',
    code_fill: '代码补全',
    subjective: '主观题',
  }
  const counts = {
    choice: 0,
    ordering: 0,
    code_fill: 0,
    subjective: 0,
  }
  state.questions.forEach((question) => {
    const type = String(question?.type || '').toLowerCase()
    if (type in counts) {
      counts[type] += 1
    }
  })
  return Object.keys(counts).map((type) => ({
    type,
    label: labelMap[type],
    count: counts[type],
  }))
})

const rewardAbilities = computed(() => {
  const gains = rewardSummary.value?.rewardAbilityGains || {}
  return [
    { key: 'coding', label: 'Coding', value: Number(gains.coding || 0) },
    { key: 'ai', label: 'AI', value: Number(gains.ai || 0) },
    { key: 'system', label: 'System', value: Number(gains.system || 0) },
    { key: 'theory', label: 'Theory', value: Number(gains.theory || 0) },
  ]
})

const statusMessageClass = computed(() =>
    state.statusMessage.includes('未通过')
        ? 'border-rose-200 bg-rose-50 text-rose-700 dark:border-rose-400/30 dark:bg-rose-500/10 dark:text-rose-300'
        : 'border-cyan-200 bg-cyan-50/80 text-cyan-700 dark:border-cyan-400/30 dark:bg-cyan-500/10 dark:text-cyan-200',
)

const initializeKnowledge = async () => {
  const payload = await loadKnowledgeConfigFromApi(props.knowledgeId)
  if (!payload) {
    config.id = String(props.knowledgeId || '')
    config.title = '知识训练副本（占位）'
    config.description = '当前节点暂无知识训练题目，后续由 Agent 根据文件内容自动生成。'
    config.source = { type: 'none', files: [], documents: {} }
    state.currentIndex = 0
    state.questions = []
    state.questionValues = {}
    state.sessionLoading = false
    state.submitted = false
    state.statusMessage = '暂无可执行题目。'
    state.reviewByQuestionId = {}
    state.rewardSummary = null
    return
  }

  config.id = String(payload.id || props.knowledgeId)
  config.title = payload.title || '知识训练副本'
  config.description = payload.description || ''
  config.source = payload.source || { type: 'none', files: [], documents: {} }

  state.currentIndex = 0
  state.questions = (payload.questions || []).map((question, index) => ({
    ...question,
    status: index === 0 ? 'active' : 'pending',
  }))
  state.questionValues = {}
  state.sessionLoading = false
  state.submitted = false
  state.statusMessage = '可直接作答并切换题目，最后统一提交评估。'
  state.reviewByQuestionId = {}
  state.rewardSummary = null

  const sessionDetail = await loadKnowledgeSessionDetailFromApi(config.id)
  applySessionDetail(sessionDetail)
}

const applySessionDetail = (sessionDetail) => {
  if (!sessionDetail || !Array.isArray(state.questions) || !state.questions.length) {
    return
  }

  const status = String(sessionDetail.status || 'not_started')
  const answerByQuestionId = new Map(
    (Array.isArray(sessionDetail.answers) ? sessionDetail.answers : []).map((item) => [
      Number(item?.questionId),
      item,
    ]),
  )

  state.questionValues = {}
  state.reviewByQuestionId = {}
  state.questions = state.questions.map((question) => {
    const answerItem = answerByQuestionId.get(Number(question.id))
    if (answerItem?.answer && typeof answerItem.answer === 'object') {
      state.questionValues[question.id] = answerItem.answer
    }
    if (answerItem && (answerItem.feedback || answerItem.score !== null || Array.isArray(answerItem.suggestions))) {
      state.reviewByQuestionId[question.id] = {
        questionId: Number(question.id),
        passed: answerItem.passed === true,
        score: Number(answerItem.score || 0),
        feedback: String(answerItem.feedback || ''),
        suggestions: Array.isArray(answerItem.suggestions) ? answerItem.suggestions : [],
      }
    }

    if (!answerItem) {
      return {
        ...question,
        status: 'pending',
      }
    }

    if (answerItem.passed === true) {
      return {
        ...question,
        status: 'completed',
      }
    }

    if (answerItem.passed === false) {
      return {
        ...question,
        status: 'failed',
      }
    }

    return {
      ...question,
      status: 'pending',
    }
  })

  if (status === 'submitted' || status === 'evaluated' || status === 'completed') {
    state.submitted = true
    state.currentIndex = Math.max(0, state.questions.length - 1)
    state.statusMessage = '检测到历史评估记录，已恢复作答结果。'
    state.rewardSummary = normalizeRewardSummary(sessionDetail)
    return
  }

  state.submitted = false
  state.rewardSummary = null
  const sessionQuestionNo = Number(sessionDetail.currentQuestionNo)
  let activeIndex = state.questions.findIndex((question) => Number(question.id) === sessionQuestionNo)
  if (activeIndex < 0) {
    activeIndex = state.questions.findIndex((question) => question.status === 'pending')
  }
  if (activeIndex < 0) {
    activeIndex = 0
  }

  state.currentIndex = activeIndex
  state.questions = state.questions.map((question, index) => {
    if (index !== activeIndex) {
      return question
    }
    if (question.status === 'pending') {
      return {
        ...question,
        status: 'active',
      }
    }
    return question
  })

  if (status === 'in_progress') {
    state.statusMessage = '已恢复上次作答进度。'
  }
}

watch(
    () => props.knowledgeId,
    () => {
      initializeKnowledge()
    },
    { immediate: true },
)

watch(
  () => currentQuestion.value?.id,
  async () => {
    await nextTick()
    scrollTimelineToCurrent()
  },
)

const registerTimelineItemRef = (questionId, element) => {
  const key = String(questionId)
  if (!element) {
    delete timelineItemRefMap.value[key]
    return
  }
  timelineItemRefMap.value[key] = element
}

const scrollTimelineToCurrent = () => {
  const key = String(currentQuestion.value?.id || '')
  if (!key) {
    return
  }
  const node = timelineItemRefMap.value[key]
  if (node && typeof node.scrollIntoView === 'function') {
    node.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
  }
}

const updateQuestionValue = (questionId, patch) => {
  state.questionValues[questionId] = {
    ...(state.questionValues[questionId] || {}),
    ...(patch || {}),
  }

  if (!state.submitted) {
    state.questions = state.questions.map((question, index) => {
      if (Number(question.id) !== Number(questionId)) {
        return question
      }
      if (question.status === 'completed' || question.status === 'failed') {
        return question
      }
      return {
        ...question,
        status: index === state.currentIndex ? 'active' : 'in_progress',
      }
    })
  }
}

const hasAnswerForQuestion = (question) => {
  const value = state.questionValues?.[question?.id] || {}
  const type = String(question?.type || '').toLowerCase()
  if (type === 'choice') {
    return Boolean(String(value.selected || '').trim())
  }
  if (type === 'ordering') {
    return Array.isArray(value.order) && value.order.length > 0
  }
  if (type === 'code_fill') {
    if (Array.isArray(value.input)) {
      return value.input.some((item) => String(item || '').trim().length > 0)
    }
    return Boolean(String(value.input || '').trim())
  }
  if (type === 'subjective') {
    return Boolean(String(value.subjectiveAnswer || '').trim())
  }
  return Object.keys(value).length > 0
}

const setActiveQuestion = (nextIndex) => {
  state.currentIndex = nextIndex
  if (state.submitted) {
    return
  }
  state.questions = state.questions.map((item, index) => {
    if (item.status === 'completed' || item.status === 'failed') {
      return item
    }
    if (index === nextIndex) {
      return {
        ...item,
        status: 'active',
      }
    }
    if (item.status === 'active') {
      return {
        ...item,
        status: state.questionValues[item.id] ? 'in_progress' : 'pending',
      }
    }
    return item
  })
}

const goPrevQuestion = () => {
  if (state.sessionLoading || state.currentIndex <= 0) {
    return
  }
  setActiveQuestion(state.currentIndex - 1)
}

const goNextQuestion = () => {
  if (state.sessionLoading || isLastQuestion.value) {
    return
  }
  setActiveQuestion(state.currentIndex + 1)
}

const jumpToQuestion = (questionId) => {
  if (state.sessionLoading) {
    return
  }
  const nextIndex = state.questions.findIndex((item) => Number(item.id) === Number(questionId))
  if (nextIndex < 0) {
    return
  }
  setActiveQuestion(nextIndex)
}

const submitCurrentQuestionAndGoNext = async () => {
  if (state.submitted) {
    goNextQuestion()
    return
  }

  if (state.sessionLoading || isLastQuestion.value || !currentQuestion.value) {
    return
  }

  state.sessionLoading = true
  state.statusMessage = '正在保存当前题目...'
  const result = await saveQuestionAnswer(currentQuestion.value)
  state.sessionLoading = false

  if (!result.ok) {
    state.statusMessage = '当前题保存失败，请先登录并重试。'
    return
  }

  state.questions = state.questions.map((question) => {
    if (Number(question.id) !== Number(currentQuestion.value.id)) {
      return question
    }
    if (question.status === 'completed' || question.status === 'failed') {
      return question
    }
    return {
      ...question,
      status: 'in_progress',
    }
  })

  state.statusMessage = '当前题答案已记录，评估将在提交时统一执行。'
  goNextQuestion()
}

const saveQuestionAnswer = async (question) => {
  const answerPayload = buildAnswerPayload(question)
  const response = await submitKnowledgeAnswerToApi({
    knowledgeId: config.id,
    questionId: question.id,
    answer: answerPayload,
    evaluateNow: false,
  })
  return {
    ok: Boolean(response?.ok && response?.payload?.ok),
    response,
  }
}

const buildAnswerPayload = (question) => {
  const current = state.questionValues[question.id] || {}
  const type = String(question?.type || '').toLowerCase()

  if (type === 'choice') {
    return {
      selected: String(current.selected || ''),
    }
  }

  if (type === 'ordering') {
    const order = Array.isArray(current.order) && current.order.length
      ? current.order
      : Array.isArray(question.items)
        ? [...question.items]
        : []
    return { order }
  }

  if (type === 'code_fill') {
    const blankCount = Math.max(0, String(question.code || '').split('___').length - 1)
    if (blankCount <= 1) {
      return { input: String(current.input || '') }
    }
    const values = Array.isArray(current.input)
      ? current.input.map((item) => String(item || ''))
      : Array.from({ length: blankCount }, (_, index) => (index === 0 ? String(current.input || '') : ''))
    return { input: values }
  }

  if (type === 'subjective') {
    return {
      subjectiveAnswer: String(current.subjectiveAnswer || ''),
    }
  }

  return current
}

const submitAllAnswers = async () => {
  if (state.submitted) {
    state.statusMessage = '该副本已提交评估，当前为结果查看模式。'
    return
  }

  if (state.sessionLoading || !state.questions.length) {
    return
  }

  state.sessionLoading = true
  state.statusMessage = '正在统一评估全部题目...'

  for (const question of state.questions) {
    const saveResult = await saveQuestionAnswer(question)
    if (!saveResult.ok) {
      state.sessionLoading = false
      state.statusMessage = `提交前保存失败（Q${question.id}），请检查登录状态并重试。`
      return
    }
  }

  const sessionResponse = await submitKnowledgeSessionToApi({
    knowledgeId: config.id,
    completed: false,
    score: 0,
    total: state.questions.length,
  })

  const payload = sessionResponse?.payload
  const data = payload?.data || null

  if (!sessionResponse?.ok && data?.rewardReason === 'already_submitted') {
    const latestSession = await loadKnowledgeSessionDetailFromApi(config.id)
    applySessionDetail(latestSession)
    state.sessionLoading = false
    state.statusMessage = '该副本已提交评估，已恢复评估结果（不可再次提交）。'
    return
  }

  if (!sessionResponse?.ok || !payload?.ok || !data) {
    state.sessionLoading = false
    state.statusMessage = '评估失败：后端未返回有效评估结果。'
    return
  }

  const evaluations = Array.isArray(data.evaluations) ? data.evaluations : []
  if (!evaluations.length && (data?.rewardReason === 'already_evaluated' || data?.rewardReason === 'already_submitted')) {
    const latestSession = await loadKnowledgeSessionDetailFromApi(config.id)
    applySessionDetail(latestSession)
    state.sessionLoading = false
    state.statusMessage = '该副本已评估，已恢复评估结果（不可再次作答）。'
    return
  }
  const evalMap = new Map(evaluations.map((item) => [Number(item?.questionId), item]))

  state.questions = state.questions.map((question) => {
    const evaluation = evalMap.get(Number(question.id))
    if (!evaluation) {
      return {
        ...question,
        status: 'failed',
      }
    }
    return {
      ...question,
      status: evaluation.passed ? 'completed' : 'failed',
    }
  })

  state.reviewByQuestionId = {}
  evaluations.forEach((item) => {
    const questionId = Number(item?.questionId)
    if (!questionId) {
      return
    }
    state.reviewByQuestionId[questionId] = {
      questionId,
      passed: Boolean(item?.passed),
      score: Number(item?.score || 0),
      feedback: String(item?.feedback || ''),
      suggestions: Array.isArray(item?.suggestions) ? item.suggestions : [],
    }
  })

  state.submitted = true
  state.rewardSummary = normalizeRewardSummary(data)
  state.sessionLoading = false

  const passedCount = Number(data.passedCount || 0)
  if (Boolean(data.completed)) {
    state.statusMessage = '全部题目评估通过，知识训练通关。'
  } else {
    state.statusMessage = `评估完成：${passedCount}/${state.questions.length} 题通过。`
  }

  if (data?.rewardApplied) {
    state.statusMessage = `${state.statusMessage} 奖励已发放：${String(data.rewardAbility || 'theory')} +${Number(data.actualXp || 0)}XP。`
  } else if (data?.rewardReason === 'already_applied') {
    state.statusMessage = `${state.statusMessage} 本次为重复提交，不重复发放奖励。`
  }
}

const handleNextOrSubmit = () => {
  if (state.submitted) {
    goNextQuestion()
    return
  }

  if (isLastQuestion.value) {
    submitAllAnswers()
    return
  }
  submitCurrentQuestionAndGoNext()
}

const timelineClass = (status, isCurrent) => {
  if (isCurrent) {
    return 'border-cyan-400 bg-cyan-50/90 text-cyan-700 ring-1 ring-cyan-300/70 dark:border-cyan-300/70 dark:bg-cyan-500/15 dark:text-cyan-200 dark:ring-cyan-300/40'
  }
  if (status === 'completed') {
    return 'border-emerald-300 bg-emerald-50/80 text-emerald-700 dark:border-emerald-400/30 dark:bg-emerald-500/10 dark:text-emerald-300'
  }
  if (status === 'failed') {
    return 'border-rose-300 bg-rose-50/80 text-rose-700 dark:border-rose-400/30 dark:bg-rose-500/10 dark:text-rose-300'
  }
  if (status === 'active') {
    return 'border-cyan-300 bg-cyan-50/80 text-cyan-700 dark:border-cyan-400/30 dark:bg-cyan-500/10 dark:text-cyan-200'
  }
  if (status === 'in_progress') {
    return 'border-amber-300 bg-amber-50/80 text-amber-700 dark:border-amber-400/30 dark:bg-amber-500/10 dark:text-amber-200'
  }
  return 'border-slate-200 bg-slate-50/80 text-slate-500 dark:border-slate-700 dark:bg-slate-800/70 dark:text-slate-300'
}

const goDashboard = () => {
  router.push({ name: 'Home' })
}

const normalizeRewardSummary = (payload) => {
  if (!payload) {
    return null
  }
  const requestedXp = Number(payload.requestedXp || 0)
  const actualXp = Number(payload.actualXp || 0)
  const rewardApplied = Boolean(payload.rewardApplied)
  const rewardAbilityGains = payload.rewardAbilityGains && typeof payload.rewardAbilityGains === 'object'
    ? payload.rewardAbilityGains
    : {}

  if (requestedXp <= 0 && actualXp <= 0 && !rewardApplied) {
    return null
  }

  return {
    requestedXp,
    actualXp,
    rewardApplied,
    rewardReason: String(payload.rewardReason || ''),
    rewardAbilityGains,
  }
}
</script>

<style scoped>
.reward-shine {
  position: relative;
  overflow: hidden;
}

.reward-shine::after {
  content: '';
  position: absolute;
  top: 0;
  left: -45%;
  width: 38%;
  height: 100%;
  background: linear-gradient(120deg, transparent, rgba(255, 255, 255, 0.6), transparent);
  transform: skewX(-20deg);
  animation: reward-sweep 2.1s ease-in-out infinite;
}

@keyframes reward-sweep {
  0% { left: -45%; }
  100% { left: 120%; }
}
</style>


