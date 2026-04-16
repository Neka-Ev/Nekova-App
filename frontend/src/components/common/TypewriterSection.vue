<template>
  <section ref="sectionRef" class="ai-assistant-section" :class="{ 'is-visible': isVisible }">
    <div class="feature-heading-wrap" :class="{ 'is-visible': isVisible }">
      <h2 class="feature-heading">关键特色，出类拔群</h2>
    </div>

    <div class="container">
      <div class="content-left panel-left">
        <h1 class="main-title">
          <span class="dynamic-wrap">
            <span class="dynamic-text">{{ currentWord }}</span>
            <span class="cursor">|</span>
          </span>
          <span class="static-text">AI 助手</span>
        </h1>

        <p class="description">
          不仅仅是聊天机器人，更是强大的智能运行平台。<br>支持<strong>复杂任务编排、工具调用与用户行为分析</strong>，让 AI 具备真正的行动力。
        </p>
      </div>

      <div class="content-right panel-right">
        <div class="chat-preview-window">
          <div class="preview-header">
            <span class="preview-dot"></span>
            <span class="preview-dot"></span>
            <span class="preview-dot"></span>
            <span class="preview-title">Nekova AI 助手预览</span>
          </div>

          <div class="preview-mode-switch-container">
            <div class="preview-mode-switch-bg">
              <button
                type="button"
                class="preview-mode-btn"
                :class="{ 'active': previewMode === 'fast' }"
                @click="setPreviewMode('fast')"
              >
                ⚡ 快速模式
              </button>
              <button
                type="button"
                class="preview-mode-btn expert"
                :class="{ 'active': previewMode === 'expert' }"
                @click="setPreviewMode('expert')"
              >
                💎 专家模式
              </button>
            </div>
          </div>

          <transition-group :name="hasBootstrappedPreview ? 'msg-float' : 'msg-none'" tag="div" class="preview-chat-area">
            <div v-for="msg in renderedMessages" :key="msg.id" :class="['preview-item', `preview-${msg.role}`]">
              <div v-if="msg.role === 'tool'" class="tool-status">
                <span v-if="msg.status === 'running'" class="tool-icon spinner"></span>
                <span v-else class="tool-icon done">✓</span>
                <span>{{ msg.text }}</span>
              </div>

              <div v-else class="preview-bubble">
                <div class="preview-text" v-html="renderPreviewMessage(msg.text)"></div>
                <button v-if="msg.role === 'ai' && currentScenario.actionLabel" type="button" class="preview-action-btn">
                  {{ currentScenario.actionLabel }}
                </button>
              </div>
            </div>
          </transition-group>

          <div class="preview-input-area">
            <textarea
              class="preview-input"
              :placeholder="previewMode === 'expert' ? '输入复杂问题，我将进行深度思考与全网检索...' : '输入基础问题，快速获得解答...'"
              disabled
            ></textarea>
            <button type="button" class="preview-send-btn" disabled>发送</button>
          </div>
        </div>
      </div>
    </div>

    <div class="container study-center-container">
      <div class="content-left panel-left study-preview-left">
        <div class="study-preview-window">
          <div class="preview-header">
            <span class="preview-dot"></span>
            <span class="preview-dot"></span>
            <span class="preview-dot"></span>
            <span class="preview-title">学习中心数据缩略</span>
          </div>

          <div class="study-range-tabs">
            <button
              v-for="range in rangeOrder"
              :key="range"
              type="button"
              class="range-pill"
              :class="{ 'is-active': activeRange === range }"
            >
              {{ rangeLabelMap[range] }}
            </button>
          </div>

          <div class="study-chart-wrap">
            <div class="usage-card usage-card--full">
              <div class="usage-head">学习时长趋势</div>
              <svg class="usage-chart" viewBox="0 0 220 92" preserveAspectRatio="none">
                <polyline class="usage-line" :points="usageLinePoints" />
              </svg>
            </div>

            <div class="study-lower-row">
              <div class="community-card">
                <div class="community-head">社区活跃度</div>
                <div class="ring-and-legend">
                  <div class="mini-ring" :style="ringStyle"></div>
                  <div class="mini-legend">
                    <span>发帖 {{ activeStudyData.communityStats.post }}</span>
                    <span>评论 {{ activeStudyData.communityStats.comment }}</span>
                    <span>点赞 {{ activeStudyData.communityStats.like }}</span>
                  </div>
                </div>
              </div>

              <div class="ranking-card">
                <div class="ranking-head">学习排行榜（Top 5）</div>
                <div class="ranking-list">
                  <div v-for="(item, index) in activeStudyData.ranking" :key="item.name" class="ranking-item">
                    <span class="rank-index">{{ index + 1 }}</span>
                    <span class="rank-name">{{ item.name }}</span>
                    <span class="rank-score">{{ item.score }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="content-right panel-right study-copy-right">
        <h1 class="main-title">
          <span class="dynamic-wrap">
            <span class="dynamic-text">{{ currentStudyWord }}</span>
            <span class="cursor">|</span>
          </span>
          <span class="static-text">学习中心</span>
        </h1>

        <p class="description">
          学习中心不止是数据看板，更像一位懂你节奏的成长搭档。<br>它会围绕 <strong>{{ activeStudyData.rangeText }}</strong>
          的学习投入、社区互动与排行表现，给你<strong>一眼可读的学习画像</strong>；你可以快速捕捉高效时段、发现薄弱环节，并据此调整下一步学习策略。
        </p>

        <div class="study-terms">
          <span v-for="term in activeStudyData.terms" :key="term" class="term-item">{{ term }}</span>
        </div>

        <router-link to="/study-center" class="study-preview-link">→前往预览</router-link>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { marked } from 'marked'

marked.setOptions({ gfm: true, breaks: true })

const sanitizeHtml = (html) => String(html || '')
  .replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, '')
  .replace(/\son\w+="[^"]*"/gi, '')
  .replace(/\son\w+='[^']*'/gi, '')

const renderPreviewMessage = (text) => sanitizeHtml(marked.parse(String(text || '')))

const words = ['多功能的', '类型丰富的', '极致响应的', '聪明好用的']
const currentWord = ref('')
let wordIndex = 0
let charIndex = 0
let isDeleting = false
let typingTimeoutId = null

const studyWords = ['可视化的', '数据驱动的', '持续追踪的', '成长导向的']
const currentStudyWord = ref('')
let studyWordIndex = 0
let studyCharIndex = 0
let studyDeleting = false
let studyTypingTimeoutId = null

const sectionRef = ref(null)
const isVisible = ref(false)
const hasCentered = ref(false)
let sectionObserver = null

const fastScenarios = [
  {
    question: '总结一下我这周的学习情况，并给3条建议。',
    toolRunning: '正在阅读分析用户数据',
    toolDone: '已完成分析',
    answer: '你这周累计学习 8.5 小时，周三和周四投入最集中，学习连续性明显提升。建议你把高强度学习时段固定在晚间，并在每次学习结束后做 5 分钟要点回顾；此外可以每周加入一次 40 分钟项目实战，把知识点转成可复用的代码与笔记。',
    actionLabel: '跳转学习中心'
  },
  {
    question: '我想提升社区活跃度，下一步做什么？',
    toolRunning: '正在统计社区行为数据',
    toolDone: '活跃度策略已生成',
    answer: '你当前的发帖频率稳定，但评论互动偏少，导致内容传播效率还没拉满。建议本周执行 2-2-1 节奏：每天 2 条高质量评论、2 次点赞、1 条问题型发帖，同时优先参与热门帖讨论，这样可显著提升曝光与获赞效率。',
    actionLabel: '前往社区论坛'
  }
]

const expertScenarios = [
  {
    question: '请系统分析我近期学习行为，并给出可执行优化方案。',
    toolRunning: 'Nova 正在深度思考与联网反思中...',
    toolDone: '深度分析已完成',
    answer: '从学习行为看，你在工作日后半段投入更高，但周末存在明显波动，说明计划执行依赖当日状态。建议采用“三段式学习策略”：第一段 20 分钟巩固旧知识，第二段 30 分钟推进新章节，第三段 10 分钟总结错题与关键词。与此同时，把社区互动绑定到学习结束后 15 分钟内完成，可提高复盘质量与长期记忆留存。若你愿意，我可以下一步为你生成一份按日历分配的 7 天学习行动表。',
    actionLabel: '生成学习行动计划'
  },
  {
    question: '我准备冲刺项目实战，如何平衡学习时长和社区互动？',
    toolRunning: 'Neka 正在深度思考与联网反思中...',
    toolDone: '策略推演完成',
    answer: '建议采用“4:1 双线推进模型”：每天 4 份时间用于项目编码与调试，1 份时间用于社区反馈与问题整理。具体可安排为：90 分钟编码实现、30 分钟测试与重构、20 分钟总结问题并发布/回复社区内容。这样既能保证项目推进速度，也能通过社区反馈快速定位盲区，形成输入-实践-输出的闭环。',
    actionLabel: '查看项目推进建议'
  }
]

const previewMode = ref('fast')
const currentScenarioIndex = ref(0)
const loopPhase = ref(0)
let loopTimeoutId = null
let messageIdSeed = 0
const hasBootstrappedPreview = ref(false)

const currentScenario = ref(fastScenarios[0])
const renderedMessages = ref([])

const activeScenarios = computed(() => (previewMode.value === 'expert' ? expertScenarios : fastScenarios))

const setPreviewMode = (mode) => {
  if (previewMode.value === mode) return
  previewMode.value = mode
}

const rangeLabelMap = {
  day: '日视图',
  week: '周视图',
  month: '月视图'
}

const studyRangeData = {
  day: {
    rangeText: '今日',
    usageSeries: [0.6, 1.1, 1.8, 1.3, 2.4, 2.0, 2.8],
    communityStats: { post: 2, comment: 5, like: 9 },
    terms: ['使用时长', '峰值时段', '社区活跃度'],
    ranking: [
      { name: 'Nova', score: '28' },
      { name: 'Bingchuanchuan', score: '25' },
      { name: 'Mika', score: '21' },
      { name: 'Lyn', score: '17' },
      { name: 'Chen', score: '15' }
    ]
  },
  week: {
    rangeText: '本周',
    usageSeries: [4.2, 5.1, 6.0, 5.4, 7.2, 8.6, 7.9],
    communityStats: { post: 8, comment: 19, like: 34 },
    terms: ['周累计时长', '活跃趋势', '互动结构'],
    ranking: [
      { name: 'Neka', score: '56' },
      { name: 'Nova', score: '49' },
      { name: 'Bingchuanchuan', score: '44' },
      { name: 'Lin', score: '38' },
      { name: 'Aru', score: '63' }
    ]
  },
  month: {
    rangeText: '本月',
    usageSeries: [18, 22, 26, 24, 29, 31, 35],
    communityStats: { post: 28, comment: 71, like: 122 },
    terms: ['月度投入', '学习节律', '社区贡献'],
    ranking: [
      { name: 'Bing', score: '85' },
      { name: 'Neka', score: '63' },
      { name: 'Nova', score: '50' },
      { name: 'Bingchuanchuan', score: '30' },
      { name: 'Kai', score: '28' }
    ]
  }
}

const activeRange = ref('day')
const rangeOrder = ['day', 'week', 'month']
const machinePhase = ref(0)
let rangeTimerId = null

const activeStudyData = computed(() => studyRangeData[activeRange.value])

const usageLinePoints = computed(() => {
  const values = activeStudyData.value.usageSeries
  const min = Math.min(...values)
  const max = Math.max(...values)
  const span = max - min || 1
  return values
    .map((value, index) => {
      const x = 10 + (index * 200) / (values.length - 1)
      const y = 78 - ((value - min) / span) * 58
      return `${x},${y}`
    })
    .join(' ')
})

const ringStyle = computed(() => {
  const { post, comment, like } = activeStudyData.value.communityStats
  const total = Math.max(post + comment + like, 1)
  const postDeg = (post / total) * 360
  const commentDeg = (comment / total) * 360
  const likeDeg = 360 - postDeg - commentDeg
  return {
    background: `conic-gradient(#2563eb 0deg ${postDeg.toFixed(1)}deg, #22c55e ${postDeg.toFixed(1)}deg ${(postDeg + commentDeg).toFixed(1)}deg, #f59e0b ${(postDeg + commentDeg).toFixed(1)}deg ${(postDeg + commentDeg + likeDeg).toFixed(1)}deg)`
  }
})

const runStudyPreviewLoop = () => {
  machinePhase.value = (machinePhase.value + 1) % rangeOrder.length
  activeRange.value = rangeOrder[machinePhase.value]
  rangeTimerId = setTimeout(runStudyPreviewLoop, 2600)
}

const runPreviewLoop = () => {
  const scenarios = activeScenarios.value
  currentScenario.value = scenarios[currentScenarioIndex.value]
  const scene = currentScenario.value

  if (loopPhase.value === 0) {
    renderedMessages.value = [{ id: ++messageIdSeed, role: 'user', text: scene.question }]
    if (!hasBootstrappedPreview.value) {
      hasBootstrappedPreview.value = true
    }
    loopPhase.value = 1
    loopTimeoutId = setTimeout(runPreviewLoop, 1200)
    return
  }

  if (loopPhase.value === 1) {
    renderedMessages.value.push({ id: ++messageIdSeed, role: 'tool', text: scene.toolRunning, status: 'running' })
    loopPhase.value = 2
    loopTimeoutId = setTimeout(runPreviewLoop, previewMode.value === 'expert' ? 2200 : 1700)
    return
  }

  if (loopPhase.value === 2) {
    const toolMsg = renderedMessages.value.find((item) => item.role === 'tool')
    if (toolMsg) {
      toolMsg.text = scene.toolDone
      toolMsg.status = 'done'
    }
    renderedMessages.value.push({ id: ++messageIdSeed, role: 'ai', text: scene.answer })
    loopPhase.value = 3
    loopTimeoutId = setTimeout(runPreviewLoop, previewMode.value === 'expert' ? 6000 : 4500)
    return
  }

  renderedMessages.value = []
  loopPhase.value = 0
  currentScenarioIndex.value = (currentScenarioIndex.value + 1) % activeScenarios.value.length
  loopTimeoutId = setTimeout(runPreviewLoop, 2200)
}

watch(previewMode, () => {
  clearTimeout(loopTimeoutId)
  renderedMessages.value = []
  loopPhase.value = 0
  currentScenarioIndex.value = 0
  runPreviewLoop()
})

const typeEffect = () => {
  const fullWord = words[wordIndex]
  if (isDeleting) {
    currentWord.value = fullWord.substring(0, charIndex - 1)
    charIndex--
  } else {
    currentWord.value = fullWord.substring(0, charIndex + 1)
    charIndex++
  }

  let typeSpeed = isDeleting ? 100 : 200

  if (!isDeleting && charIndex === fullWord.length) {
    isDeleting = true
    typeSpeed = 2000 
  } else if (isDeleting && charIndex === 0) {
    isDeleting = false
    wordIndex = (wordIndex + 1) % words.length
    typeSpeed = 500
  }

  typingTimeoutId = setTimeout(typeEffect, typeSpeed)
}

const studyTypeEffect = () => {
  const fullWord = studyWords[studyWordIndex]
  if (studyDeleting) {
    currentStudyWord.value = fullWord.substring(0, studyCharIndex - 1)
    studyCharIndex--
  } else {
    currentStudyWord.value = fullWord.substring(0, studyCharIndex + 1)
    studyCharIndex++
  }

  let typeSpeed = studyDeleting ? 100 : 200
  if (!studyDeleting && studyCharIndex === fullWord.length) {
    studyDeleting = true
    typeSpeed = 1800
  } else if (studyDeleting && studyCharIndex === 0) {
    studyDeleting = false
    studyWordIndex = (studyWordIndex + 1) % studyWords.length
    typeSpeed = 500
  }

  studyTypingTimeoutId = setTimeout(studyTypeEffect, typeSpeed)
}

onMounted(() => {
  typeEffect()
  runPreviewLoop()
  studyTypeEffect()
  activeRange.value = rangeOrder[0]
  rangeTimerId = setTimeout(runStudyPreviewLoop, 2600)

  sectionObserver = new IntersectionObserver((entries) => {
    const entry = entries[0]
    if (!entry) return
    isVisible.value = entry.isIntersecting && entry.intersectionRatio > 0.35

    if (entry.isIntersecting && entry.intersectionRatio > 0.55 && !hasCentered.value) {
      hasCentered.value = true
      sectionRef.value?.scrollIntoView({ behavior: 'smooth', block: 'center' })
    }
  }, { threshold: [0.35, 0.55] })

  if (sectionRef.value) {
    sectionObserver.observe(sectionRef.value)
  }
})

onUnmounted(() => {
  clearTimeout(typingTimeoutId)
  clearTimeout(loopTimeoutId)
  clearTimeout(studyTypingTimeoutId)
  clearTimeout(rangeTimerId)
  if (sectionObserver && sectionRef.value) {
    sectionObserver.unobserve(sectionRef.value)
  }
})
</script>

<style scoped>
.ai-assistant-section {
  width: 100%;
  max-width: 1200px;
  margin: 4rem auto; /* 与 WhyChooseUs 相同的边距 */
  padding: 0 2rem;
  background-color: transparent;
}

.feature-heading-wrap {
  opacity: 0;
  transform: translateY(22px);
  transition: transform 0.55s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.55s ease;
  margin-bottom: 16px;
}

.feature-heading-wrap.is-visible {
  opacity: 1;
  transform: translateY(0);
}

.feature-heading {
  margin: 0;
  text-align: center;
  font-size: 2rem;
  color: #15345e;
  font-family: "Microsoft YaHei", "微软雅黑", sans-serif;
  font-weight: 700;
}

.container {
  display: flex;
  align-items: center;
  justify-content: flex-end;  /* 靠右对齐 */
  gap: 4rem;
  padding-left: 10%;  /* 增加左侧内边距，可按需调整 */
  opacity: 0;
  transform: translateY(24px);
  transition: transform 0.55s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.55s ease;
}

.ai-assistant-section.is-visible .container {
  opacity: 1;
  transform: translateY(0);
}

.study-center-container {
  margin-top: 3rem;
  transition-delay: 0.08s;
}

.study-preview-left,
.study-copy-right {
  flex: 1;
}

.study-copy-right {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  justify-content: center;
}

.study-copy-right .main-title,
.study-copy-right .description,
.study-copy-right .study-terms,
.study-copy-right .study-preview-link {
  width: 100%;
  max-width: 520px;
}

.study-preview-window {
  width: min(560px, 100%);
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 18px;
  overflow: hidden;
  box-shadow: 0 20px 50px rgba(15, 23, 42, 0.15);
}

.study-range-tabs {
  display: flex;
  gap: 8px;
  padding: 10px 12px 0;
}

.range-pill {
  border: 1px solid #dbe6f3;
  background: #f8fbff;
  color: #3b587d;
  font-size: 12px;
  border-radius: 999px;
  padding: 4px 10px;
}

.range-pill.is-active {
  border-color: #93b6f6;
  background: #eaf2ff;
  color: #1d4ed8;
}

.study-chart-wrap {
  display: grid;
  grid-template-columns: 1fr;
  gap: 10px;
  padding: 10px 12px 12px;
}

.study-lower-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.usage-card--full {
  min-height: 128px;
}

.usage-card,
.community-card {
  border: 1px solid #e6edf8;
  border-radius: 12px;
  background: #f9fbfe;
  padding: 10px;
}

.usage-head,
.community-head {
  font-size: 11px;
  font-weight: 600;
  color: #4f6686;
  margin-bottom: 8px;
}

.usage-chart {
  width: 100%;
  height: 92px;
}

.usage-line {
  fill: none;
  stroke: #2563eb;
  stroke-width: 2.4;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.ring-and-legend {
  display: flex;
  align-items: center;
  gap: 10px;
}

.mini-ring {
  width: 62px;
  height: 62px;
  border-radius: 50%;
  position: relative;
}

.mini-ring::after {
  content: '';
  position: absolute;
  inset: 12px;
  border-radius: 50%;
  background: #f9fbfe;
}

.mini-legend {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 11px;
  color: #4f6686;
}

.ranking-card {
  border: 1px solid #e6edf8;
  border-radius: 12px;
  background: #f9fbfe;
  padding: 10px;
}

.ranking-head {
  font-size: 11px;
  font-weight: 600;
  color: #4f6686;
  margin-bottom: 8px;
}

.ranking-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.ranking-item {
  display: grid;
  grid-template-columns: 20px 1fr auto;
  align-items: center;
  gap: 8px;
  border-radius: 8px;
  background: #ffffff;
  border: 1px solid #e6edf8;
  padding: 4px 8px;
}

.rank-index {
  color: #1d4ed8;
  font-size: 11px;
  font-weight: 700;
}

.rank-name {
  color: #27476f;
  font-size: 11px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rank-score {
  color: #375a85;
  font-size: 11px;
  font-weight: 600;
}

.study-terms {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.term-item {
  font-size: 12px;
  color: #35557e;
  border: 1px solid #d8e5fa;
  background: #f4f8ff;
  border-radius: 999px;
  padding: 4px 10px;
}

.study-preview-link {
  margin-top: 12px;
  display: inline-block;
  font-family: "Microsoft YaHei", "微软雅黑", sans-serif;
  color: #1865f2;
  text-decoration: none;
  font-size: 14px;
  font-weight: 600;
}

.study-preview-link:hover {
  color: #0f4bc5;
}

.msg-none-enter-active,
.msg-none-leave-active {
  transition: none;
}

.msg-none-enter-from,
.msg-none-leave-to {
  opacity: 1;
  transform: none;
}

/* 左侧文本 */
.content-left {
  flex: 1;
  text-align: left;
}

.main-title {
  font-size: 2.5rem; /* 略大于 WhyChooseUs 的 2rem 以突出重点 */
  font-weight: 800;
  color: #333;
  margin-bottom: 2rem;
  font-family: serif; /* 与 WhyChooseUs 标题字体一致 */
  line-height: 1.3;
}

.dynamic-wrap {
  display: block; /* 将动态文字放在第一行 */
  margin-bottom: 0.5rem;
}

.static-text {
  display: block;
  /* 保持一个柔和的渐变色作为点缀，若想完全一致可改为 color: #333 */
  background: linear-gradient(135deg, #3b82f6 0%, #2dd4bf 100%);
  background-clip: text;
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.cursor {
  color: #3b82f6;
  animation: blink 0.8s infinite;
  margin-left: 4px;
}

.study-copy-right .static-text {
  background: linear-gradient(135deg, #7c3aed 0%, #a855f7 52%, #c084fc 100%);
  background-clip: text;
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.study-copy-right .cursor {
  background: linear-gradient(135deg, #7c3aed 0%, #c084fc 100%);
  background-clip: text;
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.description {
  font-size: 1.05rem; /* 与 WhyChooseUs 描述字号一致 */
  color: #555;        /* 与 WhyChooseUs 描述颜色一致 */
  line-height: 1.6;
  max-width: 500px;
}

.content-right {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: center;
}

.chat-preview-window {
  width: min(520px, 100%);
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 18px;
  overflow: hidden;
  box-shadow: 0 20px 50px rgba(15, 23, 42, 0.15);
}

.preview-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border-bottom: 1px solid #eef2f7;
  background: #f8fbff;
}

.preview-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #c9d8ef;
}

.preview-title {
  margin-left: auto;
  font-size: 12px;
  color: #52627c;
  font-weight: 600;
}

.preview-chat-area {
  background: #f7f8fa;
  min-height: 240px;
  max-height: 240px;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  overflow-y: auto;
}

.preview-mode-switch-container {
  padding: 10px 12px 0;
  background: #ffffff;
}

.preview-mode-switch-bg {
  display: inline-flex;
  background-color: #f1f3f5;
  border-radius: 20px;
  padding: 4px;
}

.preview-mode-btn {
  background: transparent;
  border: none;
  padding: 6px 14px;
  font-size: 12px;
  font-weight: 600;
  color: #667085;
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.25s ease;
}

.preview-mode-btn.active {
  background: #ffffff;
  color: #334155;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.preview-mode-btn.expert.active {
  color: #1865f2;
}

.preview-input-area {
  display: flex;
  gap: 8px;
  align-items: flex-end;
  padding: 10px 12px 12px;
  border-top: 1px solid #eef2f7;
  background: #ffffff;
}

.preview-input {
  flex: 1;
  min-height: 38px;
  max-height: 38px;
  resize: none;
  border: 1px solid #d9d9d9;
  border-radius: 8px;
  padding: 8px 10px;
  font-size: 12px;
  font-family: inherit;
  color: #9aa5b5;
  background: #f8fafc;
}

.preview-send-btn {
  height: 38px;
  padding: 0 14px;
  border: none;
  border-radius: 8px;
  background: #d9d9d9;
  color: #ffffff;
  font-size: 12px;
  cursor: not-allowed;
}

.msg-float-enter-active {
  transition: opacity 0.42s ease, transform 0.42s cubic-bezier(0.22, 1, 0.36, 1);
}

.msg-float-enter-from {
  opacity: 0;
  transform: translateY(10px) scale(0.985);
}

.preview-item {
  display: flex;
  width: 100%;
}

.preview-user {
  justify-content: flex-end;
}

.preview-ai,
.preview-tool {
  justify-content: flex-start;
}

.preview-bubble {
  max-width: 86%;
  border-radius: 12px;
  padding: 10px 12px;
  font-size: 12px;
  line-height: 1.5;
}

.preview-text :deep(p) {
  margin: 0;
}

.preview-text :deep(p + p) {
  margin-top: 6px;
}

.preview-text :deep(ul),
.preview-text :deep(ol) {
  margin: 6px 0 6px 16px;
  padding: 0;
}

.preview-text :deep(code) {
  background: rgba(15, 23, 42, 0.08);
  border-radius: 4px;
  padding: 1px 4px;
  font-size: 11px;
}

.preview-user .preview-bubble {
  background: #1890ff;
  color: #fff;
  border-bottom-right-radius: 4px;
}

.preview-ai .preview-bubble {
  background: #eef4ff;
  color: #1f3556;
  border: 1px solid #cfe0ff;
  border-bottom-left-radius: 4px;
}

.preview-action-btn {
  margin-top: 8px;
  border: none;
  border-radius: 999px;
  padding: 4px 10px;
  font-size: 11px;
  background: #dbeafe;
  color: #1d4ed8;
}

.tool-status {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  border: 1px dashed #b7c7e7;
  border-radius: 999px;
  color: #4c6788;
  font-size: 11px;
  background: #f8fbff;
}

.tool-icon {
  width: 14px;
  height: 14px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  font-size: 10px;
  font-weight: 700;
}

.tool-icon.spinner {
  border: 2px solid #d6e3f8;
  border-top-color: #2563eb;
  background: transparent;
  animation: spin 0.9s linear infinite;
}

.tool-icon.done {
  background: #22c55e;
  color: #fff;
}

/* 打字机光标动画 */
@keyframes blink { 
  0%, 100% { opacity: 1; } 
  50% { opacity: 0; } 
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

/* 响应式：在小屏幕上垂直排列 */
@media (max-width: 768px) {
  .container {
    flex-direction: column;
    text-align: center;
    gap: 2rem;
    padding-left: 0;
    justify-content: center;
  }

  .study-lower-row {
    grid-template-columns: 1fr;
  }

  .ring-and-legend {
    justify-content: center;
  }

  .study-terms {
    justify-content: center;
  }
}
</style>