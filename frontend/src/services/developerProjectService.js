import { developerProjectPlaygroundMock } from '../mock/developerProjectPlayground.mock'
import { projectPlaygroundConfigMock } from '../mock/projectPlaygroundConfig.mock'

const GENERATED_CONFIG_KEY = 'developer.generated.playground.configs'

const cloneData = (data) => {
  if (typeof structuredClone === 'function') {
    return structuredClone(data)
  }
  return JSON.parse(JSON.stringify(data))
}

const getCurrentUserId = () => {
  try {
    const raw = localStorage.getItem('user')
    const user = raw ? JSON.parse(raw) : null
    return Number(user?.id) || null
  } catch {
    return null
  }
}

const fetchJson = async (url, options = {}) => {
  const response = await fetch(url, {
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers || {}),
    },
    ...options,
  })

  if (!response.ok) {
    throw new Error(`Request failed: ${response.status}`)
  }

  return response.json()
}

export const getProjectPlaygroundById = (projectId) => {
  const matched = developerProjectPlaygroundMock.find((project) => project.id === Number(projectId))
  return matched ? cloneData(matched) : null
}

export const getProjectPlaygroundConfigById = (projectId) => {
  const normalizedId = String(projectId || 'python')
  const generated = getGeneratedPlaygroundConfigs().find((project) => String(project.id) === normalizedId)
  if (generated) {
    return cloneData(generated)
  }
  const matched = projectPlaygroundConfigMock.find((project) => String(project.id) === normalizedId)
  const fallback = projectPlaygroundConfigMock[0] || null
  return cloneData(matched || fallback)
}

export const loadProjectConfig = async (skillId) => {
  const userId = getCurrentUserId()
  if (!userId) {
    return getProjectPlaygroundConfigById(skillId)
  }

  try {
    const payload = await fetchJson(`/api/projects/${encodeURIComponent(String(skillId || 'python'))}?userId=${userId}`)
    const fallback = getProjectPlaygroundConfigById(skillId)

    // Phase-1 backend returns placeholder steps; keep existing mock config playable until step schema endpoint is ready.
    if (!Array.isArray(payload?.steps) || payload.steps.length === 0 || payload.placeholder) {
      return {
        ...fallback,
        id: String(payload?.id || fallback?.id || skillId || 'python'),
        skill: String(payload?.skill || fallback?.skill || fallback?.id || skillId || 'python'),
        projectName: payload?.projectName || fallback?.projectName,
        demoType: payload?.demoType || fallback?.demoType || 'none',
        sessionStatus: payload?.sessionStatus || 'not_started',
        skillProgressStatus: payload?.skillProgressStatus || 'locked',
        currentStepNo: Number(payload?.currentStepNo) || 1,
        sessionStateJson: payload?.sessionStateJson || '',
      }
    }

    return payload
  } catch {
    return getProjectPlaygroundConfigById(skillId)
  }
}

export const submitStepCompletion = async (payload) => {
  const userId = Number(payload?.userId) || getCurrentUserId()
  if (!userId) {
    return { ok: true, payload }
  }

  try {
    const response = await fetchJson('/api/projects/step-completion', {
      method: 'POST',
      body: JSON.stringify({
        ...payload,
        userId,
      }),
    })
    return {
      ok: Boolean(response?.ok),
      payload: response,
    }
  } catch {
    return { ok: false, payload }
  }
}

export const submitProjectSessionComplete = async (payload) => {
  const userId = Number(payload?.userId) || getCurrentUserId()
  if (!userId) {
    return { ok: true, payload }
  }

  try {
    const response = await fetchJson('/api/projects/session-complete', {
      method: 'POST',
      body: JSON.stringify({
        ...payload,
        userId,
      }),
    })
    return {
      ok: Boolean(response?.ok),
      payload: response,
    }
  } catch {
    return { ok: false, payload }
  }
}

const readGeneratedConfigs = () => {
  try {
    const raw = localStorage.getItem(GENERATED_CONFIG_KEY)
    const parsed = raw ? JSON.parse(raw) : []
    const configs = Array.isArray(parsed) ? parsed : []
    return configs.map((config) => ({
      ...config,
      steps: Array.isArray(config.steps)
        ? config.steps
            .map((step, index) => {
              if (step.type === 'input') {
                return {
                  id: step.id || index + 1,
                  title: step.title || '概念判断',
                  type: 'decision',
                  description: step.description || '选择正确的工程判断。',
                  hint: step.hint || '请先理解当前流程后再选择。',
                  state_note: step.state_note || '该步骤用于校准当前状态推进策略。',
                  question: '该步骤应优先推进状态机主线吗？',
                  options: ['是，先确保主线稳定推进', '否，先做额外 UI 输入'],
                  correct: '是，先确保主线稳定推进',
                }
              }
              if (step.type === 'chat') {
                return {
                  id: step.id || index + 1,
                  title: step.title || '流程状态检测',
                  type: 'api_check',
                  description: step.description || '触发一次系统检测并推进状态。',
                  hint: step.hint || '通过后状态机会进入下一阶段。',
                  state_note: step.state_note || '通过检测观察状态机向下一节点流转。',
                }
              }
              return step
            })
        : [],
    }))
  } catch (error) {
    return []
  }
}

const writeGeneratedConfigs = (configs) => {
  localStorage.setItem(GENERATED_CONFIG_KEY, JSON.stringify(configs))
}

export const getGeneratedPlaygroundConfigs = () => cloneData(readGeneratedConfigs())

export const getGeneratedProjectQuestEntries = () =>
  getGeneratedPlaygroundConfigs().map((project) => ({
    id: project.id,
    name: project.projectName,
    difficulty: 3,
    tags: ['Agent Generated', (project.demoType || 'demo').toUpperCase()],
    status: 'not_started',
    source: 'agent_generated',
  }))

export const createGeneratedPlayground = (skillNode = null) => {
  const generatedConfigs = readGeneratedConfigs()
  const seed = Date.now()
  const generatedId = Number(String(seed).slice(-8))
  const skillName = skillNode?.name || 'Agent'
  const dominantAbility = String(skillNode?.dominantAbility || 'chat').toUpperCase()
  const generatedConfig = {
    id: generatedId,
    projectName: `${skillName} 副本 ${generatedConfigs.length + 1}`,
    demoType: 'agent',
    steps: [
      {
        id: 1,
        title: '任务解析决策',
        type: 'decision',
        description: '选择是否先解析任务目标再调用工具。',
        hint: '先理解任务，再做工具路由。',
        state_note: '从任务解析节点开始，建立 Agent 决策入口。',
        question: 'Agent 首步应做什么？',
        options: ['直接执行工具', '先解析任务目标'],
        correct: '先解析任务目标',
        transition: ['agent.taskParsed'],
      },
      {
        id: 2,
        title: '调用链路排序',
        type: 'ordering',
        description: '将 Agent 执行顺序排序。',
        hint: '解析 -> 选工具 -> 执行 -> 生成结果。',
        state_note: '链路排序用于强化状态机推进顺序。',
        items: ['生成结果', '选择工具', '执行工具', '解析任务'],
        correct_order: ['解析任务', '选择工具', '执行工具', '生成结果'],
        transition: ['agent.toolSelected', 'agent.executed'],
      },
      {
        id: 3,
        title: '状态机收口检查',
        type: 'api_check',
        description: '触发检测，完成结果生成状态。',
        hint: '需先经过执行阶段。',
        state_note: '检测通过后收口到 Result 节点。',
        prerequisite_state: 'agent.executed',
        transition: ['agent.resultGenerated'],
      },
    ],
  }

  generatedConfigs.push(generatedConfig)
  writeGeneratedConfigs(generatedConfigs)

  return {
    projectConfig: cloneData(generatedConfig),
    projectEntry: {
      id: generatedConfig.id,
      name: generatedConfig.projectName,
      difficulty: 3,
      tags: ['Agent Generated', dominantAbility],
      status: 'not_started',
      source: 'agent_generated',
    },
  }
}

export const removeGeneratedPlaygroundById = (projectId) => {
  const normalizedId = Number(projectId)
  const generatedConfigs = readGeneratedConfigs()
  const nextConfigs = generatedConfigs.filter((item) => item.id !== normalizedId)
  writeGeneratedConfigs(nextConfigs)
}

export const clearGeneratedPlaygrounds = () => {
  writeGeneratedConfigs([])
}

export const simulateHelloApi = async () => {
  // Simulate an axios-like API call response for training purposes.
  await new Promise((resolve) => setTimeout(resolve, 500))
  return {
    data: {
      message: 'Hello AI',
    },
  }
}

export const checkProjectApiStep = async (step) => {
  if (!step?.api) {
    return false
  }
  const response = await simulateHelloApi()
  return step.api === '/hello' && response.data?.message === 'Hello AI'
}

export const hasUiInput = (value) => Boolean(String(value || '').trim())

export const hasChatConversation = (messages) => {
  if (!Array.isArray(messages) || messages.length < 2) {
    return false
  }
  const hasUser = messages.some((item) => item.role === 'user')
  const hasAssistant = messages.some((item) => item.role === 'assistant')
  return hasUser && hasAssistant
}
