<template>
  <section class="why-choose-us-section">
    <h2 class="section-title">为什么选择我们？</h2>

    <div class="summary-cards">
      <article v-for="(item, index) in summaryCards" :key="index" class="summary-card">
        <img :src="item.icon" :alt="item.title" class="summary-icon" />
        <h4>{{ item.title }}</h4>
        <p><strong>{{ item.desc }}</strong></p>
      </article>
    </div>

    <div ref="identityHeadingRef" class="identity-heading-wrap" :class="{ 'is-visible': identityHeadingVisible }">
      <h3 class="identity-heading">三种身份，皆有妙处</h3>
    </div>

    <div ref="learnerRef" class="role-container learner-container" :class="{ 'is-visible': learnerVisible }">
      <div class="learner-copy panel-left">
        <h3 class="learner-title learner-title--learner">
          <span class="title-role">成为学习者</span><br />
          <span class="title-sub">使用网站资源，进行特色学习</span>
        </h3>

        <div class="learner-points">
          <div v-for="(point, index) in learnerPoints" :key="index" class="point-row">
            <span class="point-icon" aria-hidden="true">✓</span>
            <span v-html="point"></span>
          </div>
        </div>
      </div>

      <div class="learner-preview panel-right">
        <div class="preview-shell">
          <div class="preview-course-reader">
            <aside class="preview-sidebar">
              <div class="preview-sidebar-head">
                <h4>阶段 1：编程基础</h4>
                <p>进度: 3 / 5</p>
              </div>
              <div class="preview-chapter-list">
                <button
                  v-for="item in chapterPreview"
                  :key="item.id"
                  type="button"
                  class="preview-chapter-item"
                  :class="{ 'is-active': item.current }"
                >
                  <span class="chapter-left">
                    <span class="chapter-num">{{ item.id }}</span>
                    <span class="chapter-title">{{ item.title }}</span>
                  </span>
                  <span v-if="item.read" class="chapter-check">✓</span>
                </button>
              </div>
            </aside>

            <main class="preview-content">
              <div class="preview-content-head">
                <span class="breadcrumb">阶段 1 / 章节 3</span>
              </div>
              <div class="preview-content-scroll">
                <h4>内置结构 - 列表</h4>
                <p>学习目标：掌握列表的创建、访问、切片和常用方法，在练习中建立数据操作直觉。</p>
                <ul>
                  <li>理解 list 的可变性与索引访问规则</li>
                  <li>掌握 append / extend / pop 等高频操作</li>
                  <li>结合 AI 助手进行错题定位与即时答疑</li>
                </ul>
                <div class="mini-code-block">list_data = [1, 2, 3]\nlist_data.append(4)\nprint(list_data)</div>
                <p>提示：学习过程中可随时向 AI 询问某一步的原理解释，系统会在课程上下文下返回更贴近当前章节的回答。</p>
              </div>
            </main>
          </div>
        </div>
      </div>
    </div>

    <div ref="developerRef" class="role-container developer-container" :class="{ 'is-visible': developerVisible }">
      <div class="developer-preview panel-left">
        <div class="preview-shell dev-shell">
          <div class="preview-content-head"><span class="breadcrumb">开发者工作台 / 等级与技能</span></div>
          <div class="dev-preview-scroll">
            <div class="dev-level-card">
              <div class="dev-level-head">
                <span>Lv.12 AI Developer</span>
                <span class="dev-xp">XP 780 / 1000</span>
              </div>
              <div class="dev-xp-track">
                <div class="dev-xp-fill"></div>
              </div>
            </div>

            <div class="dev-dual-grid">
              <div class="dev-radar-card">
                <div class="dev-mini-title">能力雷达</div>
                <svg viewBox="0 0 160 160" class="dev-radar-svg" preserveAspectRatio="xMidYMid meet">
                  <polygon v-for="(ring, index) in developerRadarRings" :key="`ring-${index}`" :points="ring" fill="none" stroke="rgba(148,163,184,0.35)" stroke-width="1" />
                  <line v-for="axis in developerRadarAxes" :key="axis.key" x1="80" y1="80" :x2="axis.x" :y2="axis.y" stroke="rgba(148,163,184,0.4)" stroke-width="1" />
                  <polygon :points="developerRadarValuePolygon" fill="rgba(34,211,238,0.24)" stroke="rgba(34,211,238,0.92)" stroke-width="2" />
                </svg>
              </div>

              <div class="dev-tree-card">
                <div class="dev-mini-title">技能树</div>
                <div class="dev-tree-graph">
                  <svg viewBox="0 0 220 140" class="dev-tree-lines" preserveAspectRatio="none">
                    <line x1="58" y1="28" x2="110" y2="70" />
                    <line x1="162" y1="28" x2="110" y2="70" />
                    <line x1="110" y1="70" x2="42" y2="114" />
                    <line x1="110" y1="70" x2="110" y2="114" />
                    <line x1="110" y1="70" x2="178" y2="114" />
                  </svg>
                  <span class="dev-node done node-a">语法</span>
                  <span class="dev-node done node-b">联调</span>
                  <span class="dev-node active node-c">流程</span>
                  <span class="dev-node node-d">架构</span>
                  <span class="dev-node node-e">优化</span>
                  <span class="dev-node node-f">AI化</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="developer-copy panel-right">
        <h3 class="learner-title learner-title--developer">
          <span class="title-role">成为开发者</span><br />
          <span class="title-sub">使用工程能力，高效推进项目</span>
        </h3>
        <div class="learner-points">
          <div v-for="(point, index) in developerPoints" :key="`dev-${index}`" class="point-row">
            <span class="point-icon" aria-hidden="true">✓</span>
            <span v-html="point"></span>
          </div>
        </div>
      </div>
    </div>

    <div ref="researcherRef" class="role-container researcher-container" :class="{ 'is-visible': researcherVisible }">
      <div class="researcher-copy panel-left">
        <h3 class="learner-title learner-title--researcher">
          <span class="title-role">成为研究者</span><br />
          <span class="title-sub">使用研究工具，沉淀深度洞察</span>
        </h3>
        <div class="learner-points">
          <div v-for="(point, index) in researcherPoints" :key="`res-${index}`" class="point-row">
            <span class="point-icon" aria-hidden="true">✓</span>
            <span v-html="point"></span>
          </div>
        </div>
      </div>

      <div class="researcher-preview panel-right">
        <div class="preview-shell research-shell">
          <div class="preview-content-head"><span class="breadcrumb">研究空间 / 学术脉动与工作台</span></div>
          <div class="research-preview-scroll">
            <div class="research-stats-grid">
              <div v-for="item in researchStatPreview" :key="item.label" class="research-stat-card">
                <span class="research-stat-label">{{ item.label }}</span>
                <span class="research-stat-value">{{ item.value }}</span>
              </div>
            </div>

            <div class="research-feed-card">
              <div class="research-mini-title">前沿学术脉动</div>
              <div class="research-feed-item" v-for="feed in researchFeedPreview" :key="feed.title">
                <span class="research-feed-tag">{{ feed.tag }}</span>
                <span class="research-feed-title">{{ feed.title }}</span>
              </div>
            </div>

            <div class="research-workspace-card">
              <div class="research-mini-title">论文拆解工作台</div>
              <div class="workspace-steps">
                <span class="workspace-step done">文献精读</span>
                <span class="workspace-step active">消融推演</span>
                <span class="workspace-step">Benchmark</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import studentIcon from '../../assets/icons/student.svg'
import bookIcon from '../../assets/icons/book.svg'
import webIcon from '../../assets/icons/web.svg'

const summaryCards = [
  { icon: studentIcon, title: '个性化学习', desc: '根据身份与进度动态匹配学习路径' },
  { icon: bookIcon, title: '高质量内容', desc: '课程、练习与资料覆盖基础到进阶' },
  { icon: webIcon, title: '实用工具集', desc: '学习、开发、研究能力统一在一个平台' }
]

const learnerPoints = [
  '按照<strong>学习步骤</strong>循序推进，清晰掌握每一阶段目标。',
  '实时与 <strong>AI 助手</strong>交流答疑，遇到问题随时反馈。',
  '通过<strong>课程与练习联动</strong>，持续巩固基础知识体系。',
  '结合<strong>学习中心统计</strong>，复盘投入时长和学习节奏。'
]

const developerPoints = [
  '通过<strong>等级成长</strong>和 XP 反馈，将项目流程学习拆解为可闯关的阶段任务。',
  '在<strong>技能树推进</strong>中逐步建立“需求分析-实现-联调-复盘”的完整工程认知。',
  '系统依据<strong>用户画像</strong>与能力短板，自动生成针对性训练题目，持续激励升级。'
]

const researcherPoints = [
  '聚合<strong>前沿学术资讯</strong>与高价值论文，快速构建研究方向的全局视野。',
  '通过<strong>论文拆解与复现工作台</strong>，将“阅读-推演-验证”转化为可执行研究流程。',
  'AI 可基于<strong>研究兴趣</strong>与历史行为生成个性化探索任务，持续提升研究效率。'
]

const chapterPreview = [
  { id: 1, title: '基础概念及环境部署', read: true, current: false },
  { id: 2, title: '基础语法与循环控制', read: true, current: false },
  { id: 3, title: '内置结构 - 列表', read: true, current: true },
  { id: 4, title: '元组与字符串切片', read: false, current: false },
  { id: 5, title: '集合与字典实战', read: false, current: false }
]

const developerRadarAxes = [
  { key: 'coding', x: 80, y: 22 },
  { key: 'ai', x: 138, y: 80 },
  { key: 'system', x: 80, y: 138 },
  { key: 'theory', x: 22, y: 80 }
]

const developerRadarRings = [
  '80,35 125,80 80,125 35,80',
  '80,50 110,80 80,110 50,80',
  '80,65 95,80 80,95 65,80'
]

const developerRadarValuePolygon = '80,44 120,80 80,102 52,80'

const researchStatPreview = [
  { label: '文献精读', value: '24' },
  { label: '复现实验', value: '8' },
  { label: '数学推导', value: '17' },
  { label: '知识节点', value: '31' }
]

const researchFeedPreview = [
  { tag: 'CVPR', title: '多模态检索与推理框架更新' },
  { tag: 'NeurIPS', title: '扩散模型效率优化新进展' }
]

const learnerRef = ref(null)
const developerRef = ref(null)
const researcherRef = ref(null)
const identityHeadingRef = ref(null)
const learnerVisible = ref(false)
const developerVisible = ref(false)
const researcherVisible = ref(false)
const identityHeadingVisible = ref(false)
let observer = null

onMounted(() => {
  observer = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (entry.target === learnerRef.value) {
        learnerVisible.value = entry.isIntersecting && entry.intersectionRatio > 0.3
      }
      if (entry.target === identityHeadingRef.value) {
        identityHeadingVisible.value = entry.isIntersecting && entry.intersectionRatio > 0.3
      }
      if (entry.target === developerRef.value) {
        developerVisible.value = entry.isIntersecting && entry.intersectionRatio > 0.3
      }
      if (entry.target === researcherRef.value) {
        researcherVisible.value = entry.isIntersecting && entry.intersectionRatio > 0.3
      }
    })
  }, { threshold: [0.3] })

  if (learnerRef.value) observer.observe(learnerRef.value)
  if (identityHeadingRef.value) observer.observe(identityHeadingRef.value)
  if (developerRef.value) observer.observe(developerRef.value)
  if (researcherRef.value) observer.observe(researcherRef.value)
})

onUnmounted(() => {
  if (observer) observer.disconnect()
})
</script>

<style scoped>
.why-choose-us-section {
  max-width: 1200px;
  margin: 4rem auto;
  padding: 0 2rem;
  text-align: left;
}

.section-title {
  font-size: 2rem;
  font-weight: 500;
  color: #333;
  margin-bottom: 2.2rem;
  font-family: serif;
  text-align: center;
}

.summary-cards {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 26px;
  margin-bottom: 56px;
}

.summary-card {
  border: 1px solid #e3ebf7;
  border-radius: 14px;
  background: #fff;
  padding: 16px;
  min-height: 178px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
}

.summary-icon {
  width: 42px;
  height: 42px;
  object-fit: contain;
  margin-bottom: 10px;
}

.summary-card h4 {
  margin: 0;
  font-size: 16px;
  color: #173b66;
}

.summary-card p {
  margin: 8px 0 0;
  font-size: 13px;
  color: #56708d;
  line-height: 1.6;
}

.identity-heading-wrap {
  opacity: 0;
  transform: translateY(24px);
  transition: transform 0.55s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.55s ease;
  margin: 22px 0 28px;
}

.identity-heading-wrap.is-visible {
  opacity: 1;
  transform: translateY(0);
}

.identity-heading {
  margin: 0;
  text-align: center;
  font-size: 2rem;
  color: #15345e;
  font-family: "Microsoft YaHei", "微软雅黑", sans-serif;
  font-weight: 700;
}

.role-container {
  display: flex;
  align-items: stretch;
  gap: 2.4rem;
  margin-bottom: 34px;
}

.panel-left,
.panel-right {
  opacity: 0;
  transition: transform 0.7s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.7s ease;
}

.panel-left {
  transform: translateX(-50px);
}

.panel-right {
  transform: translateX(50px);
}

.role-container.is-visible .panel-left,
.role-container.is-visible .panel-right {
  opacity: 1;
  transform: translateX(0);
}

.learner-copy {
  flex: 1.1;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.learner-title {
  margin: 0 0 1.2rem;
  font-size: 2.1rem;
  line-height: 1.32;
  color: #12233f;
  font-weight: bold;
  font-family: "Microsoft YaHei", "微软雅黑", sans-serif;
}

.learner-title .title-sub {
  color: #12233f;
}

.learner-title--learner .title-role {
  background: linear-gradient(135deg, #2563eb 0%, #60a5fa 52%, #93c5fd 100%);
  background-clip: text;
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.learner-title--developer .title-role {
  background: linear-gradient(135deg, #189b24 0%, #3bf67c 52%, #60fab5 100%);
  background-clip: text;
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.learner-title--researcher .title-role {
  background: linear-gradient(135deg, #7c3aed 0%, #a855f7 52%, #c084fc 100%);
  background-clip: text;
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.learner-points {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.point-row {
  display: flex;
  align-items: flex-start;
  gap: 0.62rem;
  color: #3f5875;
  font-size: 0.98rem;
  line-height: 1.65;
}

.point-row strong {
  color: #244d83;
  font-weight: 700;
}

.point-icon {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: #e2ecff;
  color: #1d4ed8;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  flex-shrink: 0;
  margin-top: 2px;
}

.learner-preview {
  flex: 0.95;
  display: flex;
  justify-content: center;
}

.developer-copy,
.researcher-copy {
  flex: 1.1;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.developer-preview,
.researcher-preview {
  flex: 0.95;
  display: flex;
  justify-content: center;
}

.preview-shell {
  width: min(560px, 100%);
  height: 420px;
  border: 1px solid #dfe8f6;
  border-radius: 16px;
  background: #ffffff;
  box-shadow: 0 16px 36px rgba(15, 23, 42, 0.14);
  overflow: hidden;
}

.dev-shell,
.research-shell {
  width: min(520px, 100%);
  height: 320px;
}

.dev-preview-scroll {
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.dev-level-card,
.dev-radar-card,
.dev-tree-card {
  border: 1px solid #dbe7fb;
  border-radius: 10px;
  background: #f8fbff;
  padding: 10px;
}

.dev-level-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 11px;
  color: #24476f;
  font-weight: 700;
}

.dev-xp {
  color: #1d4ed8;
}

.dev-xp-track {
  margin-top: 8px;
  height: 7px;
  border-radius: 999px;
  background: #dde7f8;
  overflow: hidden;
}

.dev-xp-fill {
  height: 100%;
  width: 78%;
  background: linear-gradient(90deg, #22d3ee, #8b5cf6);
}

.dev-dual-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.dev-mini-title {
  font-size: 11px;
  font-weight: 700;
  color: #355a86;
  margin-bottom: 6px;
}

.dev-radar-svg {
  width: 100%;
  height: 120px;
}

.dev-tree-graph {
  position: relative;
  height: 130px;
  border-radius: 10px;
  background: #ffffff;
  border: 1px dashed #d5e1f5;
}

.dev-node {
  font-size: 10px;
  text-align: center;
  border-radius: 50%;
  width: 44px;
  height: 44px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 1px solid #d4dff2;
  color: #4b6484;
  background: #ffffff;
  position: absolute;
  z-index: 2;
}

.dev-node.done {
  border-color: #86efac;
  color: #15803d;
  background: #ecfdf5;
}

.dev-node.active {
  border-color: #a5b4fc;
  color: #4338ca;
  background: #eef2ff;
}

.dev-tree-lines {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  z-index: 1;
}

.dev-tree-lines line {
  stroke: #bad0f5;
  stroke-width: 1.5;
}

.node-a { top: 8px; left: 36px; }
.node-b { top: 8px; right: 36px; }
.node-c { top: 48px; left: 50%; transform: translateX(-50%); }
.node-d { bottom: 8px; left: 20px; }
.node-e { bottom: 8px; left: 50%; transform: translateX(-50%); }
.node-f { bottom: 8px; right: 20px; }

.research-preview-scroll {
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.research-stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px;
}

.research-stat-card {
  border: 1px solid #dbe7fb;
  border-radius: 10px;
  background: #f8fbff;
  padding: 8px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.research-stat-label {
  font-size: 10px;
  color: #5a7190;
}

.research-stat-value {
  font-size: 14px;
  font-weight: 700;
  color: #254b7a;
}

.research-feed-card,
.research-workspace-card {
  border: 1px solid #dbe7fb;
  border-radius: 10px;
  background: #f8fbff;
  padding: 10px;
}

.research-mini-title {
  font-size: 11px;
  font-weight: 700;
  color: #355a86;
  margin-bottom: 6px;
}

.research-feed-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  color: #375572;
}

.research-feed-item + .research-feed-item {
  margin-top: 6px;
}

.research-feed-tag {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 52px;
  height: 18px;
  border-radius: 999px;
  border: 1px solid #c7d9fb;
  background: #eef4ff;
  color: #325a94;
  font-size: 10px;
  font-weight: 700;
}

.research-feed-title {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.workspace-steps {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.workspace-step {
  font-size: 10px;
  border-radius: 999px;
  padding: 4px 8px;
  border: 1px solid #d4dff2;
  color: #4b6484;
  background: #ffffff;
}

.workspace-step.done {
  border-color: #86efac;
  color: #15803d;
  background: #ecfdf5;
}

.workspace-step.active {
  border-color: #93c5fd;
  color: #1d4ed8;
  background: #eff6ff;
}

.preview-course-reader {
  display: grid;
  grid-template-columns: 210px 1fr;
  height: 100%;
}

.preview-sidebar {
  border-right: 1px solid #e6edf8;
  background: #f8fbff;
  display: flex;
  flex-direction: column;
}

.preview-sidebar-head {
  padding: 10px 10px 8px;
  border-bottom: 1px solid #e6edf8;
}

.preview-sidebar-head h4 {
  margin: 0;
  font-size: 12px;
  color: #1f3556;
}

.preview-sidebar-head p {
  margin: 4px 0 0;
  font-size: 11px;
  color: #5f7591;
}

.preview-chapter-list {
  padding: 8px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  overflow-y: auto;
}

.preview-chapter-item {
  width: 100%;
  text-align: left;
  border: 1px solid transparent;
  border-radius: 9px;
  background: transparent;
  padding: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.preview-chapter-item.is-active {
  background: #eef4ff;
  border-color: #cfe0ff;
}

.chapter-left {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.chapter-num {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  background: #dbe8fb;
  color: #1d4ed8;
  font-size: 10px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.chapter-title {
  font-size: 11px;
  color: #294566;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chapter-check {
  width: 17px;
  height: 17px;
  border-radius: 50%;
  background: #22c55e;
  color: #fff;
  font-size: 10px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.preview-content {
  display: flex;
  flex-direction: column;
  background: #f9fbfe;
}

.preview-content-head {
  padding: 10px 12px;
  border-bottom: 1px solid #e6edf8;
  font-size: 11px;
  color: #5f7591;
  background: #f3f8ff;
}

.preview-content-scroll {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}

.preview-content-scroll h4 {
  margin: 0;
  font-size: 16px;
  color: #12345a;
}

.preview-content-scroll p {
  margin: 10px 0;
  font-size: 12px;
  color: #36516f;
  line-height: 1.6;
}

.preview-content-scroll ul {
  margin: 8px 0 8px 16px;
  padding: 0;
  color: #36516f;
  font-size: 12px;
  line-height: 1.6;
}

.mini-code-block {
  margin: 10px 0;
  padding: 10px;
  border-radius: 10px;
  background: #eaf1ff;
  border: 1px solid #d6e3ff;
  font-size: 12px;
  color: #244063;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, "Liberation Mono", "Courier New", monospace;
  white-space: pre-line;
  line-height: 1.55;
}


@media (max-width: 768px) {
  .summary-cards {
    grid-template-columns: 1fr;
  }

  .learner-container {
    flex-direction: column;
  }

  .developer-container,
  .researcher-container {
    flex-direction: column;
  }

  .dev-dual-grid {
    grid-template-columns: 1fr;
  }

  .research-stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .learner-title {
    font-size: 1.75rem;
  }
}
</style>