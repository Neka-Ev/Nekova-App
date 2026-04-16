<template>
  <section class="relative isolate px-2 pb-8 pt-20 text-slate-800 dark:text-slate-100 md:px-3 md:pt-20">
    <div
      class="pointer-events-none absolute inset-0 z-0 bg-[radial-gradient(circle_at_15%_5%,rgba(56,189,248,.18),transparent_40%),radial-gradient(circle_at_85%_0%,rgba(168,85,247,.14),transparent_38%)] dark:bg-[radial-gradient(circle_at_15%_5%,rgba(34,211,238,.15),transparent_40%),radial-gradient(circle_at_85%_0%,rgba(167,139,250,.2),transparent_35%)]"
    />

    <div class="relative z-10 mx-auto mb-4 flex w-full max-w-[1360px] items-center justify-between gap-3 lg:pr-8">
      <button
        type="button"
        class="inline-flex items-center gap-1 rounded-full border border-slate-300/80 bg-white/80 px-3 py-1.5 text-xs font-medium text-slate-700 transition hover:-translate-y-0.5 hover:bg-slate-100 dark:border-slate-600/80 dark:bg-slate-900/70 dark:text-slate-200 dark:hover:bg-slate-800"
        @click="goDashboard"
      >
        <span aria-hidden="true">←</span>
        返回 Dashboard
      </button>
      <p class="truncate text-xs text-slate-500 dark:text-slate-400">{{ projectConfig.projectName }}</p>
    </div>

    <main
      class="relative z-10 mx-auto max-w-[1360px] gap-6 lg:pr-8"
      :class="completionScene
        ? 'grid place-items-center'
        : 'grid lg:grid-cols-[minmax(0,3fr)_minmax(380px,1.4fr)]'"
    >
      <section v-if="!completionScene" class="flex min-h-[560px] items-center justify-center lg:pr-4">
        <div class="w-full max-w-5xl">
          <DemoRenderer
            :demo-type="projectConfig.demoType"
            :chat-messages="demoState.chatMessages"
            :chat-draft="demoState.chatDraft"
            :api-result="demoState.apiResult"
            :api-loading="demoState.apiLoading"
            :api-called="demoState.apiCalled"
            :fastapi-state="demoState.fastapi"
            :rag-state="demoState.rag"
            :agent-state="demoState.agent"
            :fastapi-focus="demoState.focus.fastapi"
            :rag-focus="demoState.focus.rag"
            :agent-focus="demoState.focus.agent"
            :current-step="stepState.steps[stepState.currentStepIndex] || null"
            :all-completed="allCompleted"
            @update:chat-draft="updateChatDraft"
            @send-chat="handleSendChat"
            @run-api-check="runApiDemo"
          />
        </div>
      </section>

      <StepPanel
        class="transition-all duration-500 ease-[cubic-bezier(0.22,1,0.36,1)]"
        :class="completionScene ? 'w-full max-w-5xl' : 'w-full'"
        :steps="stepState.steps"
        :values="stepState.stepValues"
        :demo-state="demoState"
        :loading-step-id="stepState.checkingStepId"
        :status-message="stepState.statusMessage"
        :current-step-index="stepState.currentStepIndex"
        :all-completed="allCompleted"
        :show-completion-summary="uiState.completionReady"
        @update-step-value="updateStepValue"
        @check-step="checkStep"
        @show-summary="showCompletionSummary"
        @go-dashboard="goDashboard"
      />
    </main>
  </section>
</template>

<script setup>
import { computed, reactive, watch } from 'vue'
import { useRouter } from 'vue-router'
import DemoRenderer from './DemoRenderer.vue'
import StepPanel from './StepPanel.vue'
import {
  loadProjectConfig,
  submitStepCompletion,
  submitProjectSessionComplete,
} from '../../../services/developerProjectService'
import { submitStepRewardToApi } from '../../../services/developerAbilityService'

const router = useRouter()

const props = defineProps({
  projectId: {
    type: [String, Number],
    default: 1,
  },
})

const projectConfig = reactive({
  id: 'python',
  skill: 'python',
  projectName: '',
  demoType: 'none',
  steps: [],
})

const stepState = reactive({
  currentStepIndex: 0,
  steps: [],
  stepValues: {},
  checkingStepId: null,
  statusMessage: '按顺序完成任务步骤。',
})

const demoState = reactive({
  chatDraft: '',
  chatMessages: [],
  apiResult: null,
  apiLoading: false,
  apiCalled: false,
  fastapi: {
    serverStarted: false,
    routeMounted: false,
    schemaValidated: false,
    requestReceived: false,
    authChecked: false,
    businessProcessed: false,
    endpointDefined: false,
    responseReady: false,
    failureDetected: false,
    recovered: false,
    activeState: {
      serverBoot: false,
      routeReady: false,
      execute: false,
      response: false,
      error: false,
      recover: false,
    },
  },
  rag: {
    docLoaded: false,
    chunked: false,
    embedded: false,
    retrieved: false,
    answered: false,
  },
  agent: {
    taskParsed: false,
    toolSelected: false,
    executed: false,
    resultGenerated: false,
  },
  focus: {
    fastapi: [],
    rag: [],
    agent: [],
  },
})

const uiState = reactive({
  completionReady: false,
})

const runtimeState = reactive({
  skillAlreadyCompleted: false,
  sessionStatus: 'not_started',
})

const allCompleted = computed(
  () => stepState.steps.length > 0 && stepState.steps.every((item) => item.status === 'completed'),
)

const completionScene = computed(() => allCompleted.value && uiState.completionReady)

const initializeProject = async () => {
  const config = await loadProjectConfig(props.projectId)
  if (!config) {
    runtimeState.skillAlreadyCompleted = false
    projectConfig.id = 'python'
    projectConfig.skill = 'python'
    projectConfig.projectName = '未找到项目配置'
    projectConfig.demoType = 'none'
    projectConfig.steps = []
    stepState.steps = []
    stepState.currentStepIndex = 0
    stepState.stepValues = {}
    stepState.statusMessage = '项目配置为空，请检查 mock 下发数据。'
    return
  }

  projectConfig.id = String(config.id || props.projectId || 'python')
  projectConfig.skill = String(config.skill || config.id || 'python')
  runtimeState.sessionStatus = String(config.sessionStatus || 'not_started')
  runtimeState.skillAlreadyCompleted = String(config.skillProgressStatus || 'locked') === 'completed'
  projectConfig.projectName = config.projectName || '未命名项目'
  projectConfig.demoType = config.demoType || 'none'
  projectConfig.steps = Array.isArray(config.steps) ? config.steps : []

  const hasSteps = projectConfig.steps.length > 0
  const nextStepNo = Number(config.currentStepNo)
  const restoredIndex = runtimeState.sessionStatus === 'completed'
    ? 0
    : Number.isFinite(nextStepNo) && nextStepNo > 1
      ? Math.min(Math.max(nextStepNo - 1, 0), Math.max(projectConfig.steps.length - 1, 0))
      : 0

  stepState.currentStepIndex = restoredIndex
  stepState.steps = projectConfig.steps.map((step, index) => ({
    ...step,
    status: index < restoredIndex
        ? 'completed'
        : index === restoredIndex
          ? 'active'
          : 'pending',
  }))
  stepState.stepValues = {}
  stepState.checkingStepId = null
  stepState.statusMessage = runtimeState.skillAlreadyCompleted && hasSteps
    ? '该项目已完成，再次挑战不会重复获得能力奖励。'
    : '按顺序完成任务步骤。'
  uiState.completionReady = false

  demoState.chatDraft = ''
  demoState.chatMessages = []
  demoState.apiResult = null
  demoState.apiLoading = false
  demoState.apiCalled = false
  demoState.fastapi = {
    serverStarted: false,
    routeMounted: false,
    schemaValidated: false,
    requestReceived: false,
    authChecked: false,
    businessProcessed: false,
    endpointDefined: false,
    responseReady: false,
    failureDetected: false,
    recovered: false,
    activeState: {
      serverBoot: false,
      routeReady: false,
      execute: false,
      response: false,
      error: false,
      recover: false,
    },
  }
  demoState.rag = {
    docLoaded: false,
    chunked: false,
    embedded: false,
    retrieved: false,
    answered: false,
  }
  demoState.agent = {
    taskParsed: false,
    toolSelected: false,
    executed: false,
    resultGenerated: false,
  }
  demoState.focus = {
    fastapi: [],
    rag: [],
    agent: [],
  }

  if (config.sessionStateJson && runtimeState.sessionStatus !== 'completed') {
    try {
      const snapshot = JSON.parse(config.sessionStateJson)
      if (snapshot && typeof snapshot === 'object') {
        if (snapshot.stepValues && typeof snapshot.stepValues === 'object') {
          stepState.stepValues = snapshot.stepValues
        }
        if (snapshot.demoState && typeof snapshot.demoState === 'object') {
          Object.assign(demoState, snapshot.demoState)
        }
        if (typeof snapshot.completionReady === 'boolean') {
          uiState.completionReady = snapshot.completionReady
        }
      }
    } catch {
      // Ignore invalid snapshot payload and use fresh runtime state.
    }
  }

  syncDemoFocusByCurrentStep()
}

watch(
  () => props.projectId,
  () => {
    initializeProject()
  },
  { immediate: true },
)

const updateStepValue = (stepId, patch) => {
  stepState.stepValues[stepId] = {
    ...(stepState.stepValues[stepId] || {}),
    ...(patch || {}),
  }
}

function normalizeFocus(value) {
  if (!value) {
    return []
  }
  return Array.isArray(value) ? value : [value]
}

function syncDemoFocusByCurrentStep() {
  const step = stepState.steps[stepState.currentStepIndex]
  const focus = normalizeFocus(step?.state_focus)
  demoState.focus.fastapi = projectConfig.demoType === 'fastapi' ? focus : []
  demoState.focus.rag = projectConfig.demoType === 'rag' ? focus : []
  demoState.focus.agent = projectConfig.demoType === 'agent' ? focus : []
}

function overviewFocusForDemoType(demoType) {
  if (demoType === 'fastapi' || demoType === 'rag' || demoType === 'agent') {
    return ['__overview__']
  }
  return []
}

const updateChatDraft = (value) => {
  demoState.chatDraft = value
}

const handleSendChat = ({ user, ai }) => {
  demoState.chatMessages.push(
    { id: `u-${Date.now()}`, role: 'user', content: user },
    { id: `a-${Date.now()}-${Math.random().toString(16).slice(2, 6)}`, role: 'assistant', content: ai },
  )
  demoState.chatDraft = ''
}

const runApiDemo = async () => {
  if (demoState.apiLoading) {
    return
  }
  demoState.apiLoading = true
  await new Promise((resolve) => setTimeout(resolve, 700))
  demoState.apiResult = {
    status: 'ok',
    data: {
      message: 'Hello from API demo',
      timestamp: Date.now(),
    },
  }
  demoState.apiCalled = true
  demoState.apiLoading = false
}

const setStateByPath = (path, value = true) => {
  const keys = String(path || '').split('.')
  if (!keys.length) {
    return
  }
  let target = demoState
  for (let index = 0; index < keys.length - 1; index += 1) {
    const key = keys[index]
    if (!target[key] || typeof target[key] !== 'object') {
      return
    }
    target = target[key]
  }
  target[keys[keys.length - 1]] = value
}

const applyStepTransition = (step) => {
  const transitions = Array.isArray(step.transition)
    ? step.transition
    : step.transition
      ? [step.transition]
      : []

  transitions.forEach((transition) => {
    if (typeof transition === 'string') {
      setStateByPath(transition, true)
      return
    }
    if (transition && typeof transition === 'object' && transition.path) {
      setStateByPath(transition.path, transition.value !== false)
    }
  })

  const hasTransitionPath = (targetPath) =>
    transitions.some((item) => (typeof item === 'string' ? item === targetPath : item?.path === targetPath))

  if (hasTransitionPath('fastapi.responseReady')) {
    demoState.apiResult = {
      status: 'ok',
      data: {
        message: 'FastAPI endpoint response ready',
        state: 'response',
      },
    }
    demoState.apiCalled = true
  }

  if (hasTransitionPath('fastapi.failureDetected')) {
    demoState.apiResult = {
      status: 'error',
      data: {
        message: 'Validation Error: payload missing field',
        state: 'error',
      },
    }
    demoState.apiCalled = true
  }
}

const getSessionStateSnapshot = () => JSON.stringify({
  demoState,
  stepValues: stepState.stepValues,
  completionReady: uiState.completionReady,
})

const getStateValueByPath = (path) => {
  if (!path) {
    return false
  }
  return String(path)
    .split('.')
    .reduce((acc, key) => (acc && typeof acc === 'object' ? acc[key] : undefined), demoState)
}

const passCurrentStep = (index) => {
  stepState.steps[index].status = 'completed'
  const nextIndex = index + 1

  if (nextIndex < stepState.steps.length) {
    stepState.currentStepIndex = nextIndex
    stepState.steps[nextIndex].status = 'active'
    stepState.statusMessage = '步骤完成，已解锁下一步。'
    syncDemoFocusByCurrentStep()
    return
  }

  stepState.statusMessage = '全部流程完成，开发模拟通关。'
  uiState.completionReady = false
  const overview = overviewFocusForDemoType(projectConfig.demoType)
  demoState.focus.fastapi = projectConfig.demoType === 'fastapi' ? overview : []
  demoState.focus.rag = projectConfig.demoType === 'rag' ? overview : []
  demoState.focus.agent = projectConfig.demoType === 'agent' ? overview : []
}

const checkStep = async (step, payload = {}) => {
  if (stepState.checkingStepId) {
    return
  }

  const index = stepState.steps.findIndex((item) => item.id === step.id)
  if (index !== stepState.currentStepIndex) {
    stepState.statusMessage = '请按顺序完成当前激活步骤。'
    return
  }

  const currentStep = stepState.steps[index]
  if (!currentStep || currentStep.status !== 'active') {
    return
  }

  stepState.checkingStepId = currentStep.id
  let passed

  switch (currentStep.type) {
    case 'decision': {
      const selected = payload.selected || stepState.stepValues[currentStep.id]?.selected
      passed = selected === currentStep.correct
      break
    }
    case 'ordering': {
      const order = payload.order || stepState.stepValues[currentStep.id]?.order || []
      const expected = currentStep.correct_order || []
      passed = JSON.stringify(order) === JSON.stringify(expected)
      break
    }
    case 'system_design': {
      const selectedModules = payload.modules || stepState.stepValues[currentStep.id]?.modules || []
      const required = currentStep.required || []
      passed = required.every((item) => selectedModules.includes(item))
      break
    }
    case 'api_check': {
      const prerequisite = currentStep.prerequisite_state
      if (prerequisite) {
        passed = Boolean(getStateValueByPath(prerequisite))
      } else {
        passed = true
      }
      if (passed) {
        demoState.apiLoading = true
        await new Promise((resolve) => setTimeout(resolve, 400))
        demoState.apiLoading = false
      }
      break
    }
    default:
      passed = false
      stepState.statusMessage = `当前步骤类型 ${currentStep.type} 暂不支持，请更新项目配置。`
      break
  }

  stepState.checkingStepId = null

  if (!passed) {
    stepState.statusMessage = '检测未通过，请根据提示调整后重试。'
    return
  }

  applyStepTransition(currentStep)

  if (currentStep.reward && !runtimeState.skillAlreadyCompleted) {
    const rewardResult = await submitStepRewardToApi({
      skillId: projectConfig.skill,
      stepId: currentStep.id,
      reward: currentStep.reward,
    })
    if (rewardResult?.payload?.data && rewardResult.payload.data.applied === false) {
      runtimeState.skillAlreadyCompleted = true
    }
  }

  const finalStep = index === stepState.steps.length - 1
  const currentStepNo = Number(currentStep.id) || index + 1
  const nextStepNo = finalStep ? stepState.steps.length + 1 : currentStepNo + 1

  await submitStepCompletion({
    skillId: projectConfig.skill,
    stepId: currentStep.id,
    passed,
    finalStep,
    nextStepNo,
    sessionStateJson: getSessionStateSnapshot(),
  })

  if (finalStep) {
    runtimeState.sessionStatus = 'completed'
    runtimeState.skillAlreadyCompleted = true
  }

  passCurrentStep(index)
}

const goDashboard = async () => {
  if (allCompleted.value) {
    await submitProjectSessionComplete({
      skillId: projectConfig.skill,
      nextStepNo: 1,
      sessionStateJson: null,
    })
    runtimeState.sessionStatus = 'completed'
    runtimeState.skillAlreadyCompleted = true
  }
  router.push({ name: 'Home' })
}

const showCompletionSummary = () => {
  uiState.completionReady = true
}
</script>



