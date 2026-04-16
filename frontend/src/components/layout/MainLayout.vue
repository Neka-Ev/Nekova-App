<template>
  <div class="layout-wrapper">
    
    <!-- =========== 1. 顶部导航栏 =========== -->
    <header class="khan-header">
      <div class="header-inner">
        <div class="header-left">
          <UserProfile v-if="isLoggedIn" @logout="checkLoginStatus" />
        </div>
        <div class="header-center">
          <router-link to="/" class="logo-link">
            <img :src="logoHead" class="logo-icon" alt="Nekova logo" />
            <span class="logo-text">Nekova</span>
          </router-link>
        </div>
        <div class="header-right">
          <!-- 队友新增：探索菜单 -->
          <div v-if="isLoggedIn"  class="explore-wrap" ref="exploreMenuRef">
            <button class="explore-btn" @click="toggleExploreMenu">
              <span>探索</span>
              <svg class="dropdown-icon" viewBox="0 0 24 24" width="16" height="16" stroke="currentColor" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round">
                <polyline points="6 9 12 15 18 9"></polyline>
              </svg>
            </button>
            <div v-if="isExploreMenuOpen" class="explore-menu">
              <button class="explore-item" @click="goTo('/study-center')">学习中心</button>
              <button class="explore-item" @click="goTo('/forum')">社区论坛</button>
              <button v-if="isLoggedIn && currentUser" class="explore-item explore-item--accent" @click="goToIdentitySwitch">切换身份</button>
            </div>
          </div>
          <a v-if="!isLoggedIn" href="https://github.com/Neka_Ev/Nekova-App" target="_blank" rel="noopener noreferrer" class="github-link" title="Visit GitHub">
            <img :src="githubIcon" alt="GitHub" class="github-link-icon" />
            <span class="github-link-text">Github</span>
            <svg class="github-link-arrow" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M7 17L17 7"></path>
              <path d="M9 7h8v8"></path>
            </svg>
          </a>
        </div>
      </div>
    </header>

    <!-- =========== 2. 主体区 =========== -->
    <main class="app-main">
      <slot></slot>
    </main>

    <!-- =========== 3. 底部版权 =========== -->
    <footer v-if="!shouldHideFooter" class="app-footer">
      <div class="footer-inner">
        <div class="footer-top">
          <div class="footer-brand-block">
            <img :src="logoRow" alt="Nekova" class="footer-brand-logo-row" />
          </div>
          <div class="footer-divider"></div>

          <div class="footer-links-grid">
            <div class="footer-col">
              <h4>资源</h4>
              <a href="/web-manual" rel="noopener noreferrer">使用手册</a>
            </div>
            <div class="footer-col">
              <h4>社区</h4>
              <a href="https://github.com" target="_blank" rel="noopener noreferrer">Github</a>
            </div>
            <div class="footer-col">
              <h4>联系我们</h4>
              <a href="https://github.com/Neka-Ev" target="_blank" rel="noopener noreferrer">Neka-Github</a>
              <a href="https://github.com/Neka_Ev/Nekova-App/issues" target="_blank" rel="noopener noreferrer">反馈建议</a>
            </div>
            <div class="footer-col">
              <h4>友情链接</h4>
              <a href="https://chd.edu.cn" target="_blank" rel="noopener noreferrer">长安大学</a>
              <a href="https://www.jetbrains.com/zh-cn/" target="_blank" rel="noopener noreferrer">JetBrains IDE</a>
              <a href="https://deepseek.com" target="_blank" rel="noopener noreferrer">DeepSeek AI</a>
            </div>
          </div>
        </div>

        <div class="footer-bottom-bar">
          <img :src="logoCol" alt="Nekova logo" class="footer-logo" />
          <div class="footer-copyright-text">
            <span>© 2026 Nekova Project. All Rights Reserved.</span>
            <span>Made with <span class="heart-shine">❤️</span> by Nekova Team</span>
          </div>
        </div>
      </div>
    </footer>

    <!-- =========== 4. AI 侧边栏与悬浮球 =========== -->
    <div class="sidebar-overlay" :class="{ 'is-active': aiState.isOpen }" @click="dismiss" v-if="isLoggedIn"></div>

    <aside class="ai-sidebar" :class="{ 'is-open': aiState.isOpen }" v-if="isLoggedIn">
      
      <!-- 头部 -->
      <div class="sidebar-header">
        <div class="ai-info">
          <span class="ai-avatar">
            <img :src="openclawDarkIcon" alt="NovaClaw" class="custom-ai-icon" />
          </span>
          <span class="ai-name">{{ aiAgentName }} 智能助手</span>
        </div>
        <button class="close-btn" @click="dismiss">
          <svg viewBox="0 0 24 24" width="20" height="20" stroke="currentColor" stroke-width="2" fill="none"><line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line></svg>
        </button>
      </div>

      <!-- 内容区 -->
      <div class="sidebar-content">
        <div class="chat-message-list" ref="chatListRef">
          <div
            v-for="(msg, index) in chatList"
            :key="index"
            :class="['message-item', messageRoleClass(msg)]"
          >
            <!-- 队友新增：Tool 运行状态气泡 -->
            <div v-if="msg.role === 'tool'" class="tool-status">
              <span v-if="msg.status === 'running'" class="tool-icon spinner"></span>
              <span v-else-if="msg.status === 'done'" class="tool-icon done">✓</span>
              <span v-else class="tool-icon error">!</span>
              <span>{{ msg.displayContent || msg.content }}</span>
            </div>
            
            <!-- 普通 AI/User 气泡 -->
            <div v-else class="message-bubble">
              <div class="message-markdown" v-html="renderMessageHtml(msg)"></div>
              
              <!-- 🌟 操作按钮渲染区 (基于动作生成交互按钮) -->
              <div v-if="msg.actions && msg.actions.length > 0" class="action-btn-group">
                <button 
                  v-for="(btn, btnIndex) in msg.actions" 
                  :key="btnIndex" 
                  class="ai-action-btn" 
                  @click="handleActionClick(btn)"
                >
                  <svg viewBox="0 0 24 24" width="16" height="16" stroke="currentColor" stroke-width="2" fill="none"><line x1="5" y1="12" x2="19" y2="12"></line><polyline points="12 5 19 12 12 19"></polyline></svg>
                  {{ btn.label }}
                </button>
              </div>
            </div>
          </div>

          <!-- 🌟 极速/专家 模式独立的 Loading 动画 -->
          <div v-if="isLoading" class="message-item msg-ai">
            <div class="message-bubble loading-bubble">
              <div v-if="isExpertMode" class="expert-thinking-ui">
                <svg class="spin-icon" viewBox="0 0 24 24" width="18" height="18" stroke="currentColor" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"><line x1="12" y1="2" x2="12" y2="6"></line><line x1="12" y1="18" x2="12" y2="22"></line><line x1="4.93" y1="4.93" x2="7.76" y2="7.76"></line><line x1="16.24" y1="16.24" x2="19.07" y2="19.07"></line><line x1="2" y1="12" x2="6" y2="12"></line><line x1="18" y1="12" x2="22" y2="12"></line><line x1="4.93" y1="19.07" x2="7.76" y2="16.24"></line><line x1="16.24" y1="7.76" x2="19.07" y2="4.93"></line></svg>
                <span class="thinking-text">{{ getThinkingText() }}</span>
              </div>
              <div v-else>
                <span class="dot"></span><span class="dot"></span><span class="dot"></span>
              </div>
            </div>
          </div>
        </div>

        <div class="chat-input-area-wrapper">
          <!-- 🌟 极速/专家 模式切换胶囊 -->
          <div class="mode-switch-container">
            <div class="mode-switch-bg">
              <button class="mode-btn" :class="{'active': !isExpertMode}" @click="setMode(false)" :disabled="isLoading">
                ⚡ 快速模式
              </button>
              <button class="mode-btn expert" :class="{'active': isExpertMode}" @click="setMode(true)" :disabled="isLoading">
                💎 专家模式
              </button>
            </div>
          </div>

          <!-- 输入区 -->
          <div class="chat-input-area">
            <textarea 
              v-model="userInput" 
              :placeholder="isExpertMode ? '输入复杂问题，我将进行深度思考与全网检索...' : '输入基础问题，快速获得解答...'" 
              @keydown.enter.prevent="sendMessage"
              :disabled="isLoading"
            ></textarea>
            <button class="send-btn" @click="sendMessage" :disabled="!userInput.trim() || isLoading">
              发送
            </button>
          </div>
        </div>
      </div>
    </aside>

    <!-- 悬浮球 -->
    <div class="floating-action-group">
      <button
        v-if="isHomePage && showBackToTop"
        class="btn-float btn-back-top"
        :style="backTopStyle"
        @click="scrollToTopEaseOut"
        title="回到顶部"
      >
        <svg viewBox="0 0 24 24" width="20" height="20" stroke="currentColor" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round">
          <polyline points="18 15 12 9 6 15"></polyline>
        </svg>
      </button>
    </div>

    <button
      v-if="isLoggedIn && isMobileViewport"
      class="mobile-ai-entry"
      @click="toggleAiSidebar"
      title="打开 AI 助手"
    >
      <img :src="openclawDarkIcon" alt="AI 助手" class="mobile-ai-entry-icon" />
    </button>
  </div>
</template>

<script setup>
import { ref, nextTick, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { marked } from 'marked'
import UserProfile from '../common/UserProfile.vue'
import { useNovaClaw } from '../../composables/useNovaClaw'
import logoHead from '../../assets/icons/logo/logo-head.png'
import logoRow from '../../assets/icons/logo/logo-row.png'
import logoCol from '../../assets/icons/logo/logo-col.png'
import githubIcon from '../../assets/icons/github-icon.svg'
import { loadOml2d } from 'oh-my-live2d'
import {startGenerateKnowledgeCopyTaskToApi} from "../../services/developerKnowledgeService.js";
import openclawDarkIcon from '../../assets/icons/openclaw-dark.svg'

const route = useRoute()
const router = useRouter()

// 探索菜单状态
const isExploreMenuOpen = ref(false)
const exploreMenuRef = ref(null)

// 用户与会话状态
const isLoggedIn = ref(false)
const currentUser = ref(null)
const conversationId = ref(null)
const aiLive2dInstance = ref(null)

// 组合式 API
const { aiState, dismiss, setPendingStudySummary } = useNovaClaw()

// 🌟 专家模式状态
const isExpertMode = ref(false)
const setMode = (isExpert) => {
  if (isLoading.value) return
  isExpertMode.value = isExpert
}

// 侧边栏及弹窗监听
watch(() => aiState.isOpen, (newVal) => {
  document.body.style.overflow = newVal ? 'hidden' : ''
})

watch(() => aiState.timestamp, (newVal) => {
  if (newVal > 0 && aiState.triggerPrompt) {
    userInput.value = aiState.triggerPrompt
    const triggerMeta = aiState.triggerMeta || {}
    sendMessage({
      silentUserMessage: !!triggerMeta.silentUserMessage,
      toolStatusText: triggerMeta.toolStatusText || '',
    }) 
  }
})

// 🌟 动态角色问候语
const getGreetingMessage = (role) => {
  const roleName = role ? role.toUpperCase() : ''
  let greeting = '你好！你可以向我提问关于计算机学科的基础知识。'
  
  if (roleName === 'LEARNER') {
    greeting = '你好呀，我是 Nova！无论遇到什么编程基础或理论概念的问题，都可以随时问我哦！'
  } else if (roleName === 'DEVELOPER') {
    greeting = '你好，我是 Neka。遇到复杂的工程 Bug 或代码架构问题？我们直接看代码。'
  } else if (roleName === 'RESEARCHER') {
    greeting = '您好，我是 Bingchuanchuan。很高兴与您探讨前沿论文与深度学习架构。'
  }

  return { role: 'ai', content: greeting, displayContent: greeting }
}

const chatList = ref([])

const destroyLive2D = () => {
  if (aiLive2dInstance.value && typeof aiLive2dInstance.value.destroy === 'function') {
    aiLive2dInstance.value.destroy()
    aiLive2dInstance.value = null
  }

  const oldContainer = document.getElementById('oml2d-stage') || document.querySelector('.oml2d-stage')
  if (oldContainer) oldContainer.remove()
}

// 🌟 身份切换侦测与历史隔离
const checkLoginStatus = () => {
    const userData = localStorage.getItem('user')
    if (userData) {
        try {
            const parsedUser = JSON.parse(userData)
            const prevUserId = currentUser.value?.id ?? null
            const prevRole = (currentUser.value?.role || '').toUpperCase()
            const nextRole = (parsedUser?.role || '').toUpperCase()

            const userChanged = prevUserId !== parsedUser?.id
            const roleChanged = prevRole !== nextRole

            isLoggedIn.value = true
            currentUser.value = parsedUser

            // 初始化 Live2D 动态助手 (延迟一点等页面和基础判断走完)
            setTimeout(initLive2D, 300)

            // 角色切换也要重置会话与问候，确保助手名称和语气同步
            if (userChanged || roleChanged) {
                conversationId.value = null
                chatList.value = [getGreetingMessage(parsedUser.role)]
                isLoading.value = false
                userInput.value = ''
            }
        } catch (e) {
            console.error('解析用户信息失败', e)
            isLoggedIn.value = false
            currentUser.value = null
            conversationId.value = null
            chatList.value = [getGreetingMessage(null)]
          destroyLive2D()
        }
    } else {
        isLoggedIn.value = false
        currentUser.value = null
        conversationId.value = null
        chatList.value = [getGreetingMessage(null)]
        destroyLive2D()
    }
}

// 探索菜单辅助函数
const handleOutsideClick = (event) => {
  if (!isExploreMenuOpen.value) return
  if (exploreMenuRef.value && !exploreMenuRef.value.contains(event.target)) {
    isExploreMenuOpen.value = false
  }
}
const toggleExploreMenu = () => { isExploreMenuOpen.value = !isExploreMenuOpen.value }
const goTo = (path) => { isExploreMenuOpen.value = false; router.push(path) }
const goToIdentitySwitch = () => {
  isExploreMenuOpen.value = false
  router.push({ path: '/', query: { switch_identity: '1' } })
}

const isHomePage = computed(() => route.path === '/')
const shouldHideFooter = computed(() => {
  return route.name === 'KnowledgePlayground' || route.path.startsWith('/knowledge/')
})
const showBackToTop = ref(false)
const scrollProgressDeg = ref(0)
const backTopStyle = computed(() => ({ '--progress-deg': `${scrollProgressDeg.value}deg` }))

const handleScrollVisibility = () => {
  const y = window.scrollY
  const total = document.documentElement.scrollHeight - window.innerHeight
  showBackToTop.value = y > 220
  if (total <= 0) {
    scrollProgressDeg.value = 0
    return
  }
  const ratio = Math.max(0, Math.min(1, y / total))
  scrollProgressDeg.value = Math.round(ratio * 360)
}

const scrollToTopEaseOut = () => {
  const startY = window.scrollY
  if (startY <= 0) return
  const duration = 560
  const startTime = performance.now()
  const easeOutCubic = (t) => 1 - Math.pow(1 - t, 3)

  const step = (now) => {
    const elapsed = now - startTime
    const progress = Math.min(elapsed / duration, 1)
    const eased = easeOutCubic(progress)
    window.scrollTo(0, Math.round(startY * (1 - eased)))
    if (progress < 1) requestAnimationFrame(step)
  }

  requestAnimationFrame(step)
}

// 生命周期钩子
onMounted(() => {
    updateViewportFlags()
    checkLoginStatus()
    document.addEventListener('click', handleOutsideClick)
    window.addEventListener('user-updated', checkLoginStatus)
    window.addEventListener('scroll', handleScrollVisibility, { passive: true })
    window.addEventListener('resize', updateViewportFlags, { passive: true })
    handleScrollVisibility()
})

const buildModelConfig = () => {
  const model_config = {
    name: 'Mark',
    section: '学习者',
    path: 'https://model.hacxy.cn/Mark/Mark.model3.json',
    position: [-22, 60],
    scale: 0.105,
  }

  if (aiAgentName.value === 'Nova') {
    model_config.name = 'Mark'
    model_config.section = '学习者'
    model_config.path = 'https://model.hacxy.cn/Mark/Mark.model3.json'
    model_config.position = [-26, 62]
    model_config.scale = 0.105
  } else if (aiAgentName.value === 'Neka') {
    model_config.name = 'Hiyori'
    model_config.section = '开发者'
    model_config.path = 'https://model.hacxy.cn/Hiyori/Hiyori.model3.json'
    model_config.position = [-2, 60]
    model_config.scale = 0.1
  } else if (aiAgentName.value === 'Bingchuanchuan') {
    model_config.name = 'Mao'
    model_config.section = '研究者'
    model_config.path = 'https://model.hacxy.cn/Mao/Mao.model3.json'
    model_config.position = [-18, 50]
    model_config.scale = 0.045
  }

  return model_config
}

const initLive2D = () => {
  if (!isLoggedIn.value) {
    destroyLive2D()
    return
  }
  if (isMobileViewport.value) {
    destroyLive2D()
    return
  }

  if (aiLive2dInstance.value) {
    try { aiLive2dInstance.value.destroy() } catch (e) {}
  }

  const oldContainer = document.getElementById('oml2d-stage') || document.querySelector('.oml2d-stage')
  if (oldContainer) oldContainer.remove()

  const model_config = buildModelConfig()
  const welcomeMessage = `欢迎来到 <strong>Nekova</strong>！<br> 我是<strong>${model_config.section}</strong>的看板 <strong>${model_config.name}</strong>！`

  try {
    aiLive2dInstance.value = loadOml2d({
      mobileDisplay: !isMobileViewport.value,
      models: [
        {
          path: model_config.path,
          position: model_config.position,
          scale: model_config.scale,
        }
      ],
      menus: {
        disable: true
      },
      tips: {
        welcomeTips:{
          message:{
            daybreak: `黎明好,<br> ${welcomeMessage}`,
            morning: `早上好，${welcomeMessage}`,
            noon: `中午好，${welcomeMessage}`,
            afternoon: `下午好，${welcomeMessage}`,
            dusk: `傍晚好，<br>${welcomeMessage}`,
            night: `晚上好，${welcomeMessage}`,
            lateNight: `深夜好，${welcomeMessage}`,
            weeHours: `凌晨好，${welcomeMessage}`
          },
          duration: 5000
        },
        idleTips: {
          wordTheDay: false,
          message: ['遇到问题可以点击我唤醒AI助手哦！', '你知道吗，学习中心可以查看你的使用数据','这个网站是由来自誉为公路黄埔的长安大学的学生团队开发的！','你知道吗，Nekova 的名字来自Neka + Nova。',''],
          interval: 20000
        },
        copyTips: {
          message: ['复制成功了！可以顺利粘贴~'],
          duration: 2000
        },
        messageLine: 4,
        style: { offsetY: 10 ,fontSize: '16px', padding: '8px 12px', background: 'rgba(0,0,0,0.7)', color: '#fff', borderRadius: '8px', width: '80%'}
      }
    })

    const attachClick = setInterval(() => {
      const canvasRoot = document.getElementById('oml2d-stage') || document.querySelector('.oml2d-stage')
      if (canvasRoot) {
        canvasRoot.addEventListener('click', () => {
          aiState.isOpen = !aiState.isOpen
        })
        canvasRoot.style.cursor = 'pointer'
        clearInterval(attachClick)
      }
    }, 500)

    setTimeout(() => clearInterval(attachClick), 15000)
  } catch (e) {
    console.error('Live2D Assistant Init Failed: ', e)
  }
}

onBeforeUnmount(() => {
    document.removeEventListener('click', handleOutsideClick)
    window.removeEventListener('user-updated', checkLoginStatus)
    window.removeEventListener('scroll', handleScrollVisibility)
    window.removeEventListener('resize', updateViewportFlags)
  destroyLive2D()
})
watch(() => route.path, () => {
    checkLoginStatus()
    isExploreMenuOpen.value = false
    handleScrollVisibility()
})

// 角色计算
const aiAgentName = computed(() => {
    if (!currentUser.value || !currentUser.value.role) return 'IT Home'
    const role = currentUser.value.role.toUpperCase()
    if (role === 'LEARNER') return 'Nova'
    if (role === 'DEVELOPER') return 'Neka'
    if (role === 'RESEARCHER') return 'Bingchuanchuan'
    return 'IT Home'
})

// 🌟 动态思考文案
const getThinkingText = () => {
    const agent = aiAgentName.value
    if (agent === 'Nova') return 'Nova 正在深度思考与联网反思中...'
    if (agent === 'Neka') return 'Neka 正在深度思考与联网反思中...'
    if (agent === 'Bingchuanchuan') return 'Bingchuanchuan 正在深度思考与联网反思中...'
    return 'AI 正在深度思考中...'
}

const userInput = ref('')
const isLoading = ref(false)
const chatListRef = ref(null)
const isPublishingPost = ref(false)

// AI 动作执行策略：
// - confirm: 全部动作走确认按钮
// - hybrid: 命中白名单的跳转自动执行，其它动作走确认按钮
const aiActionPolicy = ref('hybrid')

// Hybrid 模式下允许自动执行的 followup 白名单
const HYBRID_AUTO_NAVIGATE_FOLLOWUP_WHITELIST = new Set([
  'study_summary',
])

const scrollToBottom = async () => {
  await nextTick()
  if (chatListRef.value) chatListRef.value.scrollTop = chatListRef.value.scrollHeight
}

// Markdown 渲染配置
marked.setOptions({ gfm: true, breaks: false })

const sanitizeHtml = (html) => String(html || '')
  .replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, '')
  .replace(/\son\w+="[^"]*"/gi, '')
  .replace(/\son\w+='[^']*'/gi, '')

const renderMessageHtml = (msg) => sanitizeHtml(marked.parse(msg?.displayContent || msg?.content || ''))

const messageRoleClass = (msg) => {
  if (msg?.role === 'user') return 'msg-user'
  if (msg?.role === 'system') return 'msg-system'
  if (msg?.role === 'tool') return 'msg-tool'
  return 'msg-ai'
}

// 指令参数解析
const parseActionParams = (rawParams) => {
  const result = {}
  if (!rawParams) return result
  rawParams.split(',').forEach((segment) => {
    const index = segment.indexOf(':')
    if (index <= 0) return
    const key = segment.slice(0, index).trim().toLowerCase()
    const value = segment.slice(index + 1).trim().replace(/^"|"$/g, '')
    if (key) result[key] = value
  })
  return result
}

const normalizeFollowup = (followup) => String(followup || '').trim().toLowerCase()

const isPublishPostIntent = (userMessage) => {
  const normalized = String(userMessage || '').trim().toLowerCase()
  if (!normalized) return false

  // 仅当用户明确提出“发布帖子”诉求时，才展示一键发布按钮
  const publishIntentRegex = new RegExp(
    [
      '(发布|发|帮我发|帮我发布|发帖|发一篇|写一篇|生成一篇).{0,8}(帖子|贴文|文章)',
      '(帖子|贴文|文章).{0,8}(发布|发到|发去).{0,8}(社区|论坛)',
      '(post|publish).{0,12}(forum|community)',
      '(forum|community).{0,12}(post|publish)'
    ].join('|'),
    'i'
  )

  return publishIntentRegex.test(normalized)
}

const isHybridAutoNavigateFollowup = (followup) => {
  return HYBRID_AUTO_NAVIGATE_FOLLOWUP_WHITELIST.has(normalizeFollowup(followup))
}

const shouldAutoExecuteNavigate = (action) => {
  if (!action || action.type !== 'NAVIGATE') return false
  if (aiActionPolicy.value !== 'hybrid') return false
  return isHybridAutoNavigateFollowup(action.followup)
}

const executeNavigateAction = (navAction) => {
  if (navAction.followup === 'study_summary') setPendingStudySummary(true)

  if (!navAction.keep_chat) dismiss()
  else aiState.isOpen = true
  chatList.value.push({ role: 'system', displayContent: '🚀 正在为您跳转至相关页面...' })
  scrollToBottom()

  setTimeout(() => {
    if (!navAction.keep_chat) {
      dismiss()
    } else {
      aiState.isOpen = true
    }
    router.push(navAction.path)
  }, 1500)
}

// 🌟 核心 1：处理手动点击按钮跳转
const handleActionClick = (btnAction) => {
  if (btnAction.type === 'NAVIGATE') {
    executeNavigateAction(btnAction)
  } else if (btnAction.type === 'PUBLISH_POST') {
    executePublishPostAction(btnAction)
  }
}

const decodeBase64Utf8 = (encodedValue) => {
  try {
    const binary = atob(String(encodedValue || ''))
    const bytes = Uint8Array.from(binary, c => c.charCodeAt(0))
    return new TextDecoder('utf-8').decode(bytes)
  } catch (_) {
    return ''
  }
}

const normalizePostText = (rawText) => {
  const text = String(rawText || '')
    .replace(/`{1,3}/g, '')
    .replace(/\*{1,3}/g, '')
    .replace(/^\s{0,3}#{1,6}\s*/gm, '')
    .replace(/^\s*[-*+]\s+/gm, '')
    .replace(/\n{3,}/g, '\n\n')
    .trim()
  return text
}

const executePublishPostAction = async (postAction) => {
  if (isPublishingPost.value) return
  if (!currentUser.value?.id) {
    chatList.value.push({ role: 'system', displayContent: '请先登录后再发布帖子。' })
    scrollToBottom()
    return
  }

  const title = normalizePostText(postAction.title)
  const content = normalizePostText(postAction.content)
  if (!title || !content) {
    chatList.value.push({ role: 'system', displayContent: '帖子标题或内容为空，无法发布。' })
    scrollToBottom()
    return
  }

  isPublishingPost.value = true
  chatList.value.push({ role: 'system', displayContent: '📝 正在一键发布帖子，请稍候...' })
  scrollToBottom()

  try {
    const response = await fetch('/api/posts', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        title,
        content,
        authorId: currentUser.value.id
      })
    })

    if (!response.ok) {
      throw new Error(`发帖失败，状态码: ${response.status}`)
    }

    chatList.value.push({ role: 'system', displayContent: '✅ 帖子发布成功，正在带你前往社区查看。若你对文风不满意，继续告诉我“请把帖子改得更专业/更简洁/更有案例”，我会立即美化重写。' })
    scrollToBottom()

    setTimeout(() => {
      router.push({ path: '/forum', query: { refresh: String(Date.now()) } })
    }, 800)
  } catch (error) {
    chatList.value.push({ role: 'system', displayContent: `❌ 自动发帖失败：${error.message}` })
    scrollToBottom()
  } finally {
    isPublishingPost.value = false
  }
}

// 🌟 核心 2：处理静默 UI 控制
const executeAiCommand = (actionType, params) => {
  const normalizedAction = (actionType || '').toUpperCase()
  if (normalizedAction === 'UI_CONTROL' && params.command) {
    if (params.command === 'toggle_dark_mode') {
      document.body.classList.toggle('dark-theme')
      chatList.value.push({ role: 'system', displayContent: '🌙 已为您切换页面主题' })
      scrollToBottom()
    }
  }
}

// 🌟 发送消息主逻辑
const sendMessage = async ({ silentUserMessage = false, toolStatusText = '' } = {}) => {
  const message = userInput.value.trim()
  if (!message || isLoading.value) return
  const allowPublishPostAction = isPublishPostIntent(message)

  if (!isLoggedIn.value || !currentUser.value) {
      chatList.value.push({ role: 'ai', displayContent: '请先登录以使用 AI 助手功能。' })
      return
  }

  // 追加用户气泡
  if (!silentUserMessage) chatList.value.push({ role: 'user', displayContent: message })

  // 队友逻辑：追加 tool 气泡
  let toolMessageIndex = -1
  if (silentUserMessage && toolStatusText) {
    chatList.value.push({ role: 'tool', status: 'running', displayContent: toolStatusText })
    toolMessageIndex = chatList.value.length - 1
  }

  userInput.value = ''
  isLoading.value = true
  scrollToBottom()

  try {
    let finalMessageToSend = message
    if (aiState.currentContext) {
      finalMessageToSend = `(补充背景信息：${aiState.currentContext})\n我的问题是：${message}`
    }

    // 透传模式字段给后端
    const payload = {
        userId: currentUser.value.id,
        message: finalMessageToSend,
        conversationId: conversationId.value,
        mode: isExpertMode.value ? "expert" : "fast" 
    }

    const headers = { 'Content-Type': 'application/json' }
    if (currentUser.value?.token) headers['Authorization'] = `Bearer ${currentUser.value.token}`

    const response = await fetch('/api/ai/chat', { method: 'POST', headers: headers, body: JSON.stringify(payload) })
    if (!response.ok) throw new Error(`请求失败, 状态码: ${response.status}`)
    
    const data = await response.json()
    if (data.conversationId) conversationId.value = data.conversationId
    
    const aiRawText = data.response
    let extractedActions = [] // 🌟 重启按钮组装数组

    // 解析动作正则
    const actionRegex = /\[ACTION:\s*([^,\]]+)\s*,\s*([^\]]+)\]/g
    let match;
    while ((match = actionRegex.exec(aiRawText)) !== null) {
      const actionType = match[1].trim().toUpperCase()
      const params = parseActionParams(match[2].trim())

      if (actionType === 'NAVIGATE' && params.path) {
        const navAction = {
          type: 'NAVIGATE',
          path: params.path,
          keep_chat: String(params.keep_chat || '').toLowerCase() === 'true',
          followup: params.followup,
        }

        // Hybrid 模式下，学习总结动作自动执行；其它动作仍由用户确认
        if (shouldAutoExecuteNavigate(navAction)) {
          executeNavigateAction(navAction)
          continue
        }

        // 🌟 组装按钮数据，等待用户点击
        let btnLabel = '👉 前往相关页面'
        if (params.path.includes('/course/')) btnLabel = '👉 前往学习该章节'

        extractedActions.push({
          ...navAction,
          label: btnLabel
        })
      } else if (actionType === 'PUBLISH_POST') {
        if (!allowPublishPostAction) continue

        const title = params.title_b64 ? decodeBase64Utf8(params.title_b64) : (params.title || '')
        const content = params.content_b64 ? decodeBase64Utf8(params.content_b64) : (params.content || '')

        if (title && content) {
          extractedActions.push({
            type: 'PUBLISH_POST',
            title,
            content,
            label: '📝 一键发布到社区'
          })
        }
      } else {
        // 其他无UI界面的命令直接执行
        executeAiCommand(actionType, params)
      }
    }

    // 清洗文本用于展示
    const displayContent = aiRawText.replace(/\[ACTION:.*?\]/g, '').trim()

    // 队友逻辑：结束 tool 状态
    if (toolMessageIndex >= 0 && chatList.value[toolMessageIndex]) {
      chatList.value[toolMessageIndex].status = 'done'
      chatList.value[toolMessageIndex].displayContent = '用户数据分析完成'
    }

    // 推入最终气泡及按钮
    chatList.value.push({
      role: 'ai', 
      content: aiRawText,
      displayContent: displayContent,
      actions: extractedActions 
    })

  } catch (error) {
    console.error('API 请求出错:', error)
    if (toolMessageIndex >= 0 && chatList.value[toolMessageIndex]) {
      chatList.value[toolMessageIndex].status = 'error'
      chatList.value[toolMessageIndex].displayContent = '用户数据分析失败，请稍后重试'
    }
    chatList.value.push({ role: 'ai', displayContent: `❌ 连接服务失败 (${error.message})，请稍后重试。` })
  } finally {
    isLoading.value = false
    scrollToBottom()
  }
}

// 视口相关
const isMobileViewport = ref(false)

const updateViewportFlags = () => {
  if (typeof window === 'undefined') return
  // Keep mobile rule simple and stable across browsers.
  isMobileViewport.value = window.innerWidth <= 768
}

const toggleAiSidebar = () => {
  aiState.isOpen = !aiState.isOpen
}

watch(isMobileViewport, () => {
  if (!isLoggedIn.value) return
  if (isMobileViewport.value) {
    destroyLive2D()
  } else {
    initLive2D()
  }
})
</script>

<style scoped>
/* ========================================================
   CSS 样式区 (包含了所有最新的布局、Markdown 和动画细节)
   ======================================================== */
.layout-wrapper { display: flex; flex-direction: column; min-height: 100vh;}
.app-main { flex: 1; margin-top: 20px;  }
.app-footer { width: 100%; margin-top: 36px; background: #ffffff; border-top: 1px solid #e2e8f0; }
.footer-inner { width: 100%; max-width: 1400px; margin: 0 auto; padding: 24px 32px 14px; box-sizing: border-box; display: flex; flex-direction: column; gap: 16px; }
.footer-top { display: grid; grid-template-columns: 1fr auto 4fr; gap: 40px; padding-bottom: 18px; border-bottom: 1px solid #edf2f8; }
.footer-brand-block { border-radius: 14px; background: #f7fbff; border: 1px solid #e3ecfb; display: flex; align-items: center; justify-content: center; padding: 14px; box-shadow: 0 0 14px rgba(24, 101, 242, 0.16); }
.footer-brand-logo-row { width: 100%; max-width: 240px; height: auto; object-fit: contain; }
.footer-divider { width: 1px; height: 78px; align-self: center; background: linear-gradient(180deg, rgba(24, 101, 242, 0), rgba(24, 101, 242, 0.45), rgba(24, 101, 242, 0)); }
.footer-links-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 20px; }
.footer-col h4 { margin: 0 0 10px; color: #1b3557; font-size: 14px; }
.footer-col a { display: block; color: #5c728e; font-size: 13px; line-height: 1.9; text-decoration: none; }
.footer-col a:hover { color: #1865f2; }
.footer-bottom-bar { display: flex; align-items: center; gap: 10px; color: #728197; font-size: 13px; padding-top: 12px; }
.footer-logo { width: 24px; height: 24px; object-fit: contain; }
.footer-copyright-text { display: flex; flex-direction: column; gap: 4px; }
.heart-shine { display: inline-block; background: linear-gradient(120deg, #ef4444 30%, #ffd5d5 50%, #ef4444 70%); background-size: 220% 100%; -webkit-background-clip: text; background-clip: text; color: transparent; animation: heart-sweep 1.8s linear infinite; }
.khan-header { position: fixed; top: 0; left: 0; width: 100%; height: 65px; background-color: #ffffff; border-bottom: 1px solid #e2e8f0; z-index: 1000; display: flex; justify-content: center; }
.header-inner { width: 100%; max-width: 1400px; height: 100%; padding: 0 32px; box-sizing: border-box; display: flex; align-items: center; justify-content: space-between; }
.header-left, .header-right { flex: 1; display: flex; align-items: center; }
.header-center { flex: 1; display: flex; justify-content: center; align-items: center; }
.header-left { justify-content: flex-start; }
.header-right { justify-content: flex-end; gap: 24px; }
.github-link {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 6px 10px;
  border-radius: 10px;
  background: #eaf2ff;
  border: 1px solid #cfe0ff;
  color: #1d4ed8;
  text-decoration: none;
  transition: all 0.2s ease;
}
.github-link:hover {
  background: #dbeafe;
  border-color: #bcd4ff;
  transform: translateY(-1px);
}
.github-link-icon {
  width: 16px;
  height: 16px;
  object-fit: contain;
}
.github-link-text {
  font-size: 13px;
  font-weight: 700;
  line-height: 1;
}
.github-link-arrow {
  opacity: 0.9;
}
.explore-wrap { position: relative; }
.explore-btn { display: flex; align-items: center; gap: 6px; background: transparent; color: #1865f2; border: 1px solid #1865f2; font-size: 1rem; font-weight: 600; cursor: pointer; padding: 6px 14px; border-radius: 4px; transition: all 0.2s ease; }
.explore-btn:hover { background-color: rgba(24, 101, 242, 0.08); }
.dropdown-icon { margin-top: 2px; }
.explore-menu { position: absolute; right: 0; top: calc(100% + 8px); min-width: 176px; background: rgba(255,255,255,0.98); border-radius: 14px; border: 1px solid #e2e8f0; box-shadow: 0 14px 30px rgba(15, 23, 42, 0.15); overflow: hidden; padding: 6px; backdrop-filter: blur(10px); transform-origin: top right; animation: explore-pop 0.18s cubic-bezier(0.22, 1, 0.36, 1); }
.explore-item { display: block; width: 100%; text-align: left; background: transparent; border: none; padding: 10px 12px; color: #1e3559; cursor: pointer; font-size: 14px; border-radius: 10px; transition: background-color 0.2s ease, color 0.2s ease, transform 0.2s ease; }
.explore-item:hover { background: #eff5ff; transform: translateY(-1px); }
.explore-item--accent { color: #1865f2; font-weight: 700; }
.explore-item--accent:hover { background: rgba(24, 101, 242, 0.09); }
@keyframes explore-pop { from { opacity: 0; transform: translateY(-8px) scale(0.98); } to { opacity: 1; transform: translateY(0) scale(1); } }
.logo-link { display: flex; align-items: center; gap: 10px; text-decoration: none; }
.logo-icon { width: 28px; height: 28px; object-fit: contain; }
.logo-text { font-size: 1.4rem; font-weight: 800; color: #173f7a; letter-spacing: -0.5px; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; }
@keyframes heart-sweep { from { background-position: 200% 0; } to { background-position: -20% 0; } }

/* AI 侧边栏及气泡 */
.sidebar-overlay { position: fixed; top: 0; left: 0; width: 100vw; height: 100vh; background-color: rgba(0, 0, 0, 0.4); backdrop-filter: blur(2px); z-index: 1001; opacity: 0; visibility: hidden; transition: all 0.3s ease; }
.sidebar-overlay.is-active { opacity: 1; visibility: visible; }
.ai-sidebar { position: fixed; top: 0; right: 0; width: 600px; max-width: 90vw; height: 100vh; background-color: #ffffff; box-shadow: -4px 0 24px rgba(0, 0, 0, 0.1); z-index: 1002; display: flex; flex-direction: column; transform: translateX(100%); transition: transform 0.4s cubic-bezier(0.25, 1, 0.5, 1); }
.ai-sidebar.is-open { transform: translateX(0); }
.sidebar-header { display: flex; justify-content: space-between; align-items: center; padding: 16px 20px; border-bottom: 1px solid #f0f0f0; background: #fff; z-index: 2; }
.ai-info { display: flex; align-items: center; gap: 12px; }
.ai-avatar { font-size: 1.5rem; background: transparent; width: 36px; height: 36px; display: flex; justify-content: center; align-items: center; border-radius: 50%; }
.ai-name { font-size: 1.05rem; font-weight: 600; color: #333; }
.close-btn { background: transparent; border: none; color: #999; cursor: pointer; padding: 4px; border-radius: 6px; display: flex; justify-content: center; align-items: center; transition: all 0.2s; }
.close-btn:hover { background: #f5f5f5; color: #333; }
.sidebar-content { flex: 1; display: flex; flex-direction: column; background-color: #f7f8fa; overflow: hidden; }
.chat-message-list { flex: 1; padding: 20px; overflow-y: auto; display: flex; flex-direction: column; gap: 16px; }
.message-item { display: flex; width: 100%; flex-direction: column; }
.msg-ai { align-items: flex-start; }
.msg-ai .message-bubble { background: #eef4ff; color: #1f3556; border: 1px solid #cfe0ff; border-bottom-left-radius: 4px; }
.msg-user { align-items: flex-end; }
.msg-user .message-bubble { background: #1890ff; color: #ffffff; border-bottom-right-radius: 4px; }
.message-bubble { max-width: 85%; padding: 10px 14px; border-radius: 12px; font-size: 0.95rem; line-height: 1.45; word-break: break-word; box-shadow: 0 2px 6px rgba(0,0,0,0.02); }

/* 输入区样式 */
.chat-input-area { padding: 16px; background: #ffffff; border-top: 1px solid #f0f0f0; display: flex; gap: 10px; align-items: flex-end; }
.chat-input-area textarea { flex: 1; height: 44px; min-height: 44px; max-height: 120px; padding: 10px 14px; border: 1px solid #d9d9d9; border-radius: 8px; resize: none; font-family: inherit; font-size: 0.95rem; outline: none; transition: border-color 0.2s; overflow-y: auto; }
.chat-input-area textarea:focus { border-color: #1890ff; }
.send-btn { height: 44px; padding: 0 20px; background-color: #1890ff; color: #fff; border: none; border-radius: 8px; font-weight: 500; cursor: pointer; transition: background 0.2s, opacity 0.2s; }
.send-btn:hover:not(:disabled) { background-color: #40a9ff; }
.send-btn:disabled { background-color: #d9d9d9; cursor: not-allowed; opacity: 0.7; }

/* 悬浮球与其他 */
.floating-action-group { position: fixed; right: 40px; bottom: 40px; z-index: 999; display: flex; flex-direction: column; gap: 16px; }
.btn-float { width: 48px; height: 48px; border-radius: 50%; background-color: #ffffff; border: 1px solid #e2e8f0; box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08); cursor: pointer; display: flex; align-items: center; justify-content: center; transition: all 0.3s ease; }
.btn-float:hover { transform: translateY(-3px); box-shadow: 0 6px 16px rgba(0, 0, 0, 0.15); }
.btn-ai { background: linear-gradient(135deg, #e6f7ff 0%, #bae0ff 100%); border: none; }
.btn-ai:hover { background: linear-gradient(135deg, #bae0ff 0%, #91caff 100%); }
.btn-back-top { color: #1d4ed8; border: 1px solid #bed2ff; background: #eef4ff; position: relative; }
.btn-back-top:hover { background: #dce9ff; }
.btn-back-top::before {
  content: '';
  position: absolute;
  inset: -4px;
  border-radius: 50%;
  background: conic-gradient(#2563eb var(--progress-deg), #dbeafe 0deg);
  z-index: -1;
}
.custom-ai-icon, .float-ai-icon { width: 26px; height: 26px; object-fit: contain; }
.float-ai-icon { width: 28px; }
.msg-system { align-items: center; margin: 10px 0; }
.msg-system .message-bubble { background-color: transparent; color: #888; font-size: 12px; padding: 4px 12px; border-radius: 20px; border: 1px dashed #ccc; text-align: center; box-shadow: none; }

/* Tool 工具样式 */
.msg-tool { align-items: center; }
.tool-status { display: inline-flex; align-items: center; gap: 8px; padding: 6px 12px; border: 1px dashed #b7c7e7; border-radius: 999px; color: #4c6788; font-size: 12px; background: #f8fbff; }
.tool-icon { width: 14px; height: 14px; display: inline-flex; align-items: center; justify-content: center; border-radius: 50%; font-size: 11px; font-weight: 700; }
.tool-icon.spinner { border: 2px solid #d6e3f8; border-top-color: #2563eb; background: transparent; animation: tool-spin 0.9s linear infinite; }
.tool-icon.done { background: #22c55e; color: #fff; }
.tool-icon.error { background: #ef4444; color: #fff; }
@keyframes tool-spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }

/* Markdown 深度控制 */
.message-markdown :deep(p) { margin: 0; }
.message-markdown :deep(p + p) { margin-top: 4px; }
.message-markdown :deep(ul), .message-markdown :deep(ol) { margin: 4px 0 4px 16px; padding: 0; }
.message-markdown :deep(code) { background: rgba(15, 23, 42, 0.07); border-radius: 4px; padding: 1px 4px; font-size: 12px; }
.message-markdown :deep(pre) { margin: 6px 0; padding: 8px; border-radius: 8px; overflow-x: auto; background: rgba(15, 23, 42, 0.08); }
.message-markdown :deep(pre code) { background: transparent; padding: 0; }
.message-markdown :deep(a) { color: #2563eb; font-weight: 500; text-decoration: underline; }

/* 🌟 极速/专家 模式胶囊及等待动画 */
.loading-bubble { padding: 14px 18px !important; }
.expert-thinking-ui { display: flex; align-items: center; gap: 8px; color: #1865f2; font-weight: 500; font-size: 0.9rem; }
.spin-icon { animation: spin 2s linear infinite; }
@keyframes spin { 100% { transform: rotate(360deg); } }
.dot {
  width: 7px;
  height: 7px;
  background-color: #999;
  border-radius: 50%;
  display: inline-block;
  margin: 0 2px;
  transform-origin: center;
  animation: dot-pulse 1s infinite ease-in-out;
}
.dot:nth-child(1) { animation-delay: -0.32s; }
.dot:nth-child(2) { animation-delay: -0.16s; }
@keyframes dot-pulse {
  0%,
  100% {
    transform: scale(0.8);
    opacity: 0.45;
  }
  50% {
    transform: scale(1.35);
    opacity: 1;
  }
}

.mode-switch-container { padding: 12px 16px 0 16px; display: flex; justify-content: flex-start; }
.mode-switch-bg { display: inline-flex; background-color: #f1f3f5; border-radius: 20px; padding: 4px; }
.mode-btn { background: transparent; border: none; padding: 6px 16px; font-size: 0.85rem; font-weight: 600; color: #666; border-radius: 16px; cursor: pointer; transition: all 0.3s ease; display: flex; align-items: center; gap: 4px; }
.mode-btn.active { background-color: #ffffff; color: #333; box-shadow: 0 2px 8px rgba(0,0,0,0.08); }
.mode-btn.expert.active { color: #1865f2; }

/* 🌟 动作按钮组 */
.action-btn-group { margin-top: 12px; display: flex; flex-direction: column; gap: 8px; }
.ai-action-btn { display: inline-flex; align-items: center; gap: 6px; background-color: #14bf96; color: white; border: none; padding: 8px 16px; border-radius: 6px; font-size: 13px; font-weight: 500; cursor: pointer; transition: background-color 0.2s, transform 0.1s; align-self: flex-start; }
.ai-action-btn:hover { background-color: #10a380; }
.ai-action-btn:active { transform: scale(0.98); }

.mobile-ai-entry {
  position: fixed;
  left: 16px;
  bottom: 18px;
  width: 52px;
  height: 52px;
  border-radius: 50%;
  border: 1px solid #dbe7ff;
  background: #eef4ff;
  box-shadow: 0 6px 16px rgba(37, 99, 235, 0.22);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  z-index: 1003;
}
.mobile-ai-entry:active { transform: scale(0.97); }
.mobile-ai-entry-icon { width: 28px; height: 28px; object-fit: contain; }
</style>

