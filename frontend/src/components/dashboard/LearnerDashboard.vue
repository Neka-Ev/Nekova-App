<template>
  <div class="learner-dashboard-wrapper">
    
    <!-- ================= 1. 顶部欢迎横幅 ================= -->
    <div class="welcome-canvas">
      <img src="/src/assets/icons/openclaw-dark.svg" alt="NovaClaw" class="canvas-mascot" />
      <div class="canvas-text">
        <h1 class="title">你好！我是NovaClaw，<br>开启你的AI人工智能之旅</h1>
        <p class="subtitle">有任何问题都可以点击Mark唤醒我 </p>
      </div>
    </div>

    <div class="dashboard-content">

      <!-- ================= 2. 学习路径 (AI 初学者路线) ================= -->
      <section class="learning-path-section">
        <div class="section-header text-center">
          <h2 class="section-title">AI 初学者学习路线</h2>
          <p class="section-desc">按照科学的学习顺序，从零基础逐步迈向大模型技术前沿</p>
        </div>

        <div class="timeline-container">
          <template v-for="(node, index) in learningPath" :key="index">
            <div :class="['timeline-row', index % 2 === 0 ? 'is-left' : 'is-right']">

              <div class="content-cell left-content">
                <div v-if="index % 2 === 0" class="node-content text-right">
                  <h3>阶段 {{ index + 1 }}：{{ node.title }}</h3>
                  <p>{{ node.desc }}</p>
                  <router-link :to="`/course/${node.courseId}`" class="action-link" v-if="node.status === 'active'">开始学习 &rarr;</router-link>
                  <span class="locked-text" v-else>即将上线 🔒</span>
                </div>
              </div>
              
              <!-- 中间圆圈 -->
              <div class="circle-cell">
                <div :class="['node-circle', node.status]">
                  {{ index + 1 }}
                </div>
              </div>
              <div class="content-cell right-content">
                <div v-if="index % 2 !== 0" class="node-content text-left">
                  <h3>阶段 {{ index + 1 }}：{{ node.title }}</h3>
                  <p>{{ node.desc }}</p>
                  <router-link :to="`/course/${node.courseId}`" class="action-link" v-if="node.status === 'active'">开始学习 &rarr;</router-link>
                  <span class="locked-text" v-else>即将上线 🔒</span>
                </div>
              </div>         
            </div>
            
            <div v-if="index < learningPath.length - 1" class="timeline-connector">
              <div class="connector-cell">
                <svg class="diagonal-line" viewBox="0 0 100 100" preserveAspectRatio="none">
                  <line v-if="index % 2 === 0" x1="0" y1="0" x2="100" y2="100" class="svg-path" />
                  <line v-else x1="100" y1="0" x2="0" y2="100" class="svg-path" />
                </svg>
              </div>
            </div>
          </template>
        </div>
      </section>


<!-- ================= 3. 学习社区 (特性展示风格) ================= -->
      <section class="community-section">
        <div class="community-feature-block">
          <!-- 图标 (模仿截图中的大图标) -->
          <div class="feature-icon">
            <svg viewBox="0 0 24 24" width="56" height="56" stroke="currentColor" stroke-width="1.5" fill="none" stroke-linecap="round" stroke-linejoin="round">
              <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path>
              <circle cx="9" cy="7" r="4"></circle>
              <path d="M23 21v-2a4 4 0 0 0-3-3.87"></path>
              <path d="M16 3.13a4 4 0 0 1 0 7.75"></path>
            </svg>
          </div>
          <!-- 标题 -->
          <h3 class="feature-title">AI 炼丹社区</h3>
          <!-- 介绍描述 -->
          <p class="feature-desc">
            加入我们的圈子，与志同道合的开发者一起交流模型、分享经验、答疑解惑。
          </p>
          <!-- 纯文本蓝色入口 -->
          <router-link to="/forum" class="text-link-enter">
            加入社区 &rarr;
          </router-link>
        </div>
      </section>

    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const learningPath = ref([
  { title: '编程基础', desc: '掌握 Python 语法、面向对象编程，以及 NumPy、Pandas 等数据处理核心库，为后续算法实现打下代码地基。', status: 'active' ,courseId: 'python'},
  { title: '数学基础', desc: '重温线性代数、微积分与概率论。不需要手推所有公式，但需理解矩阵运算与梯度的几何本质。', status: 'active' ,courseId: 'math'},
  { title: '机器学习', desc: '学习传统经典算法（线性回归、分类、聚类、决策树），掌握 Scikit-learn 模型训练、评估与参数调优。', status: 'active' ,courseId: 'ml'},
  { title: '深度学习', desc: '深入多层神经网络（MLP）、CNN 和 RNN 架构，使用 PyTorch 框架构建并训练你的第一个视觉/文本模型。', status: 'active' ,courseId: 'dl'}
])

// 删除了原来的 discussions 数据，因为不需要在这里展示帖子了
</script>

<style scoped>
/* ================= 全局与顶部横幅 ================= */
.learner-dashboard-wrapper { width: 100%; display: flex; flex-direction: column; align-items: center; padding-bottom: 100px; }
.welcome-canvas { width: 100%; padding-top: 60px; padding-bottom: 50px; display: flex; justify-content: center; align-items: center; gap: 32px; }
.canvas-mascot { width: 120px; height: 120px; opacity: 0.95; }
.canvas-text { display: flex; flex-direction: column; gap: 8px; text-align: left; }
.title { font-size: 1.8rem; font-weight: 800; color: #1e293b; line-height: 1.3; margin: 0; }
.subtitle { font-size: 1rem; color: #64748b; margin: 0; line-height: 1.6; }

/* ================= 核心内容区约束 ================= */
.dashboard-content { width: 100%; max-width: 1200px; display: flex; flex-direction: column; gap: 100px; padding: 0 32px; box-sizing: border-box; }
.section-header { margin-bottom: 30px; }
.text-center { text-align: center; }
.section-title { font-size: 2rem; font-weight: 800; color: #1e293b; margin: 0 0 12px 0; }
.section-desc { font-size: 1.05rem; color: #64748b; margin: 0; }

/* ================= 学习路径 ================= */
.learning-path-section { width: 100%; display: flex; flex-direction: column; align-items: center; }
.timeline-container { width: 100%; max-width: 1000px; display: flex; flex-direction: column; }
.timeline-row { display: grid; grid-template-columns: 1fr 240px 1fr; align-items: center; width: 100%; }
.is-left .circle-cell { justify-content: flex-end; }
.is-right .circle-cell { justify-content: flex-start; }
.circle-cell { display: flex; width: 100%; }
.node-circle { width: 44px; height: 44px; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-weight: 700; font-size: 1.1rem; z-index: 2; box-shadow: 0 0 0 5px #ffffff; }
.node-circle.active { background-color: #4285f4; color: white; }
.node-circle.locked { background-color: #cbd5e1; color: white; }
.content-cell { padding: 0 40px; } 
.text-right { text-align: right; }
.text-left { text-align: left; }
.node-content h3 { font-size: 1.35rem; font-weight: 700; color: #1e293b; margin: 0 0 10px 0; }
.node-content p { font-size: 1rem; color: #64748b; line-height: 1.6; margin: 0 0 14px 0; }
.action-link { color: #4285f4; text-decoration: none; font-weight: 600; font-size: 0.95rem; transition: opacity 0.2s; }
.action-link:hover { opacity: 0.8; }
.locked-text { color: #94a3b8; font-size: 0.95rem; font-weight: 500; }
.timeline-connector { display: grid; grid-template-columns: 1fr 240px 1fr; width: 100%; }
.connector-cell { grid-column: 2; width: 100%; height: 120px; display: flex; justify-content: center; align-items: center; padding: 0 22px; box-sizing: border-box; }
.diagonal-line { width: 100%; height: 100%; overflow: visible; }
.svg-path { stroke: #cbd5e1; stroke-width: 3px; stroke-linecap: round; vector-effect: non-scaling-stroke; }

/* ================= 学习社区 (特性展示风格) ================= */
.community-section {
  width: 100%;
  display: flex;
  justify-content: center;
  padding: 40px 0 80px 0;
}

.community-feature-block {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  max-width: 500px; /* 限制宽度让文字折行更好看 */
}

.feature-icon {
  margin-bottom: 24px;
  color: #1e293b; /* 接近黑色的深灰色，类似截图图标颜色 */
}

.feature-title {
  font-size: 1.5rem;
  font-weight: 700;
  color: #1e293b;
  margin: 0 0 16px 0;
}

.feature-desc {
  font-size: 1.05rem;
  color: #64748b;
  line-height: 1.6;
  margin: 0 0 24px 0;
}

/* 纯蓝字入口链接 */
.text-link-enter {
  font-size: 1.1rem;
  font-weight: 600;
  color: #4285f4; /* 蓝色字体 */
  text-decoration: none;
  transition: all 0.2s ease;
  padding: 8px 16px;
}
.text-link-enter:hover {
  color: #3367d6; /* 悬浮时变深蓝 */
  text-decoration: underline; /* 悬浮时显示下划线增加交互感 */
}

/* ================= 响应式 ================= */
@media (max-width: 900px) {
  .timeline-row { grid-template-columns: 1fr 160px 1fr; } 
  .timeline-connector { grid-template-columns: 1fr 160px 1fr; }
}

@media (max-width: 768px) {
  .welcome-canvas { flex-direction: column; text-align: center; }
  .canvas-text { text-align: center; }
  
  .timeline-row { grid-template-columns: 60px 1fr; gap: 16px; }
  .content-cell { padding: 0 0 0 10px; grid-column: 2; }
  .circle-cell { grid-column: 1; justify-content: center !important; }
  .is-left .content-cell { text-align: left; }
  .node-content.text-right { text-align: left; }

  .timeline-connector { grid-template-columns: 60px 1fr; }
  .connector-cell { grid-column: 1; padding: 0; height: 60px; }
  .diagonal-line { width: 3px; background-color: #cbd5e1; height: 100%; border-radius: 2px; }
  .svg-path { display: none; } 
}
</style>