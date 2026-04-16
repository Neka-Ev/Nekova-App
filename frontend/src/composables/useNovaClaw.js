import { reactive } from 'vue'

// 全局响应式状态
const aiState = reactive({
  isOpen: false,        // 控制右下角聊天窗是否展开
  currentContext: '',   // 【层次一】隐式上下文：AI 偷偷知道你在看什么
  triggerPrompt: '',    // 【层次二】一键触发：要自动填入并发送给 AI 的文字
  triggerMeta: null,
  timestamp: 0,         // 用于触发重复相同指令的更新
  pendingStudySummary: false,
  studyCenterSnapshot: null
})

export function useNovaClaw() {
  
  // 1. 设置隐式上下文 (层次一：走到哪，AI 跟到哪)
  const setContext = (contextStr) => {
    aiState.currentContext = contextStr
    console.log('[NovaClaw 视界更新]', contextStr)
  }

  // 2. 一键召唤 AI (层次二：点杀式提问)
  const summon = (prompt, contextOverride = '', triggerMeta = null) => {
    aiState.isOpen = true // 弹开抽屉
    
    if (contextOverride) {
      aiState.currentContext = contextOverride
    }
    
    // 赋予最新指令，更新时间戳强制触发监听
    aiState.triggerPrompt = prompt
    aiState.triggerMeta = triggerMeta
    aiState.timestamp = Date.now() 
    
    console.log('[NovaClaw 收到指令]', prompt)
  }

  // 3. 关闭 AI
  const dismiss = () => {
    aiState.isOpen = false
  }

  const setPendingStudySummary = (pending) => {
    aiState.pendingStudySummary = !!pending
  }

  const consumePendingStudySummary = () => {
    const pending = aiState.pendingStudySummary
    aiState.pendingStudySummary = false
    return pending
  }

  const setStudyCenterSnapshot = (snapshot) => {
    aiState.studyCenterSnapshot = snapshot || null
  }

  return {
    aiState,
    setContext,
    summon,
    dismiss,
    setPendingStudySummary,
    consumePendingStudySummary,
    setStudyCenterSnapshot
  }
}