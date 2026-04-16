<template>
  <div class="course-reader-wrapper">
    <!-- 左侧侧边栏：章节目录 -->
    <aside class="course-sidebar">
      <div class="sidebar-header">
        <h2>{{ currentCourse?.title }}</h2>
        <p class="progress-text">进度: {{ currentIndex + 1 }} / {{ chapters.length }}</p>
      </div>
      <nav class="chapter-list">
        <a 
          v-for="(chapter, index) in chapters" 
          :key="index"
          href="#"
          @click.prevent="goToChapter(index)"
          class="chapter-item"
          :class="{ 'is-active': currentIndex === index }"
        >
          <span class="chapter-num">{{ index + 1 }}</span>
          <span class="chapter-title">{{ chapter.title }}</span>
        </a>
      </nav>
    </aside>

    <!-- 右侧主内容区 -->
    <main class="course-content">
      <div class="content-header">
        <span class="breadcrumb">{{ currentCourse?.title }} / {{ currentChapter.title }}</span>
      </div>

      <div class="markdown-body">
        <h1>{{ currentChapter.title }}</h1>
        
        <!-- 加载状态 -->
        <div v-if="isLoading" class="loading-state">
          <div class="spinner"></div>
          <p>正在加载内容，请稍候...</p>
        </div>

        <template v-else>
          <!-- 模式 A：渲染普通 Markdown 文件 -->
          <div v-if="!isNotebook" class="custom-md-style" v-html="mdHtmlContent"></div>

          <!-- 模式 B：渲染 Jupyter Notebook (.ipynb) 文件 -->
          <div v-else class="notebook-render-box">
            <!-- 兜底显示：如果没解析出 cell，直接显示提示 -->
            <div v-if="notebookCells.length === 0" class="custom-md-style">
              <p style="color:red;">⚠️ 无法解析该 Notebook 文件的单元格。文件可能损坏或格式不支持。</p>
            </div>

            <!-- 正常渲染 Cell -->
            <div v-for="(cell, index) in notebookCells" :key="index" class="nb-cell">
              <!-- Markdown 单元格 -->
              <div v-if="cell.type === 'markdown'" class="custom-md-style" v-html="cell.content"></div>
              
              <!-- Code 单元格 -->
              <div v-else-if="cell.type === 'code'" class="nb-code-cell">
                <div class="nb-input">
                  <div class="nb-prompt">In [{{ cell.execution_count || ' ' }}]:</div>
                  <pre><code>{{ cell.source }}</code></pre>
                </div>
                <!-- 输出结果 -->
                <div v-if="cell.outputs && cell.outputs.length > 0" class="nb-outputs">
                  <div v-for="(out, outIdx) in cell.outputs" :key="outIdx" class="nb-output-item">
                    <div class="nb-prompt out-prompt">Out[{{ cell.execution_count || ' ' }}]:</div>
                    <pre v-if="out.type === 'text'" class="nb-out-text">{{ out.content }}</pre>
                    <img v-else-if="out.type === 'image'" :src="out.content" class="nb-out-image" alt="output plot"/>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </template>
      </div>

      <!-- 底部翻页控制台 -->
      <div class="pagination-footer">
        <button class="page-btn prev-btn" :disabled="currentIndex === 0" @click="prevChapter">
          <svg viewBox="0 0 24 24" width="20" height="20" stroke="currentColor" stroke-width="2" fill="none"><polyline points="15 18 9 12 15 6"></polyline></svg>
          <div class="btn-text">
            <span class="label">上一章</span>
            <span class="title" v-if="currentIndex > 0">{{ chapters[currentIndex - 1].title }}</span>
          </div>
        </button>

        <button class="page-btn next-btn" :disabled="currentIndex === chapters.length - 1" @click="nextChapter">
          <div class="btn-text text-right">
            <span class="label">下一章</span>
            <span class="title" v-if="currentIndex < chapters.length - 1">{{ chapters[currentIndex + 1].title }}</span>
          </div>
          <svg viewBox="0 0 24 24" width="20" height="20" stroke="currentColor" stroke-width="2" fill="none"><polyline points="9 18 15 12 9 6"></polyline></svg>
        </button>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { marked } from 'marked'

const route = useRoute()
const router = useRouter()

// ================= 统一的课程数据库 =================
const courseDatabase = {
  'python': {
    title: '阶段 1：编程基础',
    basePath: '/docs/python/',
    chapters: [
      { title: '基础概念及环境部署', filename: '1_基础概念及环境部署.md' },
      { title: '基础语法-操作符-循环控制', filename: '2_基础语法-操作符-循环控制.md' },
      { title: '内置结构-列表', filename: '3_内置结构-列表.md' },
      { title: '内置结构-元组-字符串-切片', filename: '4_内置结构-元组-字符串-bytes-bytearray-切片.md' },
      { title: 'Python的封装与解构-集合', filename: '5_Python的封装与解构-集合.md' },
      { title: '内置结构-字典', filename: '6_内置结构-字典.md' },
      { title: '列表解析式-生成器', filename: '7_列表解析式-生成器.md' },
      { title: 'Python内建函数-迭代器', filename: '8_Python内建函数-迭代器.md' },
      { title: '函数定义-位置参数-返回值', filename: '9_函数定义-位置参数-返回值.md' },
      { title: '函数嵌套-作用域-闭包', filename: '10_函数嵌套-作用域-闭包-LEGB-函数销毁.md' },
      { title: '函数的执行流程-递归-匿名函数', filename: '11_函数的执行流程-函数递归-匿名函数-生成器.md' },
      { title: '树-基础知识-二叉树', filename: '12_树-基础知识-二叉树-完全二叉树-斜树.md' },
      { title: '高阶函数-柯里化-装饰器', filename: '13_高阶函数-柯里化-装饰器.md' },
      { title: '函数参数检测-inspect模块', filename: '14_函数参数检测-inspect模块.md' },
      { title: '偏函数-lru_cache', filename: '15_reduce-pratial偏函数-lru_cache.md' },
      { title: '文件操作-StringIO', filename: '16_文件操作-StringIO-BytesIO.md' },
      { title: '路径操作-shutil模块', filename: '17_路径操作-shutil模块.md' },
      { title: 'csv文件-ini文件处理', filename: '18_csv文件-ini文件处理.md' },
      { title: '(补)序列化-反序列化-json', filename: '19_(补)序列化-反序列化-json-pickle.md' },
      { title: '(补)正则表达式-re模块', filename: '20_(补)正则表达式-re模块-argparse模块.md' },
      { title: '(补)日志分析项目-窗口滑动', filename: '21_(补)日志分析项目-窗口滑动.md' },
      { title: '(补)生产者消费者模型', filename: '22_(补)生产者消费者模型-Queue分发.md' },
      { title: '面向对象基础-封装-属性', filename: '23_面向对象基础-封装-属性-方法-访问控制.md' },
      { title: '面向对象基础-多继承', filename: '24_面向对象基础-多继承-super-mro-Mixin.md' },
      { title: '面向对象高级-魔术方法基础', filename: '25_面向对象高级-魔术方法基础.md' },
      { title: '面向对象高级-上下文管理-反射', filename: '26_面向对象高级-上下文管理-反射.md' },
      { title: '面向对象高级-描述器', filename: '27_面向对象高级-描述器.md' },
      { title: '异常处理-模块化', filename: '29_异常处理-模块化.md' },
      { title: '包管理-动态导入-插件化开发', filename: '30_包管理-动态导入-插件化开发.md' },
      { title: 'gogs安装-git基础', filename: '31_gogs安装-git基础.md' },
      { title: '并发编程-线程-多线程', filename: '32_并发编程-线程-多线程.md' },
      { title: '并发编程-线程同步-Event-lock', filename: '33_并发编程-线程同步-Event-lock.md' },
      { title: '并发编程-Rlock-Condition-Semaphore', filename: '34_并发编程-Rlock-Condition-Semaphore.md' },
      { title: '并发编程-GIL-多进程', filename: '35_并发编程-GIL-多进程.md' },
      { title: '网络编程-TCP编程', filename: '36_网络编程-TCP编程.md' },
      { title: '网络编程-UDP编程', filename: '37_网络编程-UDP编程.md' },
      { title: '网络编程-socketserver', filename: '38_网络编程-socketserver.md' },
      { title: '同步-异步-IO多路复用', filename: '39_同步-异步-IO多路复用.md' },
      { title: '数据库基础', filename: '40_数据库基础.md' },
      { title: '数据库-pymysql', filename: '41_数据库-pymysql.md' },
      { title: '数据库-pymysql-DBUtils', filename: '41_数据库-pymysql-DBUtils.md' },
      { title: '数据库-ORM-SQLAlchemy', filename: '42_数据库-ORM-SQLAlchemy.md' },
      { title: 'celery异步任务队列', filename: '43_celery异步任务队列.md' }
    ]
  },
  'math': {
    title: '阶段 2：数学基础',
    basePath: '/docs/math/',
    chapters: [
      { title: 'Chapter 1', filename: 'Chapter 01 Walkthrough.ipynb' },
      { title: 'Chapter 2', filename: 'Chapter 02 Walkthrough.ipynb' },
      { title: 'Chapter 3', filename: 'ch03_walkthrough.ipynb' },
      { title: 'Chapter 4', filename: 'Chapter 4 Walkthrough.ipynb' },
      { title: 'Chapter 5', filename: 'Chapter 5 Walkthrough.ipynb' },
      { title: 'Chapter 6', filename: 'ch06_walkthrough.ipynb' },
      { title: 'Chapter 7', filename: 'ch08_walkthrough.ipynb' },
      { title: 'Chapter 8', filename: 'ch09_walkthrough.ipynb' },
      { title: 'Chapter 9', filename: 'ch10 walkthrough.ipynb' },
      { title: 'Chapter 10', filename: 'ch11walkthrough.ipynb' },
      { title: 'Chapter 11', filename: 'ch12walkthrough.ipynb' },
      { title: 'Chapter 12', filename: 'Chapter13Walkthrough.ipynb' },
      { title: 'Chapter 13', filename: 'Chapter 14 Walkthrough.ipynb' },
      { title: 'Chapter 14', filename: 'Chapter 15 Walkthrough.ipynb' },
      { title: 'Chapter 15', filename: 'Chapter 16 Walkthrough.ipynb' }
    ]
  },
  'ml': {
    title: '阶段 3：机器学习基础',
    basePath: '/docs/machine-learning/',
    chapters: [
      { title: 'Chapter 1 决策树1.1', filename: '01-sklearn决策树.ipynb' },
      { title: 'Chapter 2 决策树1.2', filename: '02-信息熵计算.ipynb' },
      { title: 'Chapter 3 决策树1.3', filename: '03-使用信息熵寻找最优划分.ipynb' },
      { title: 'Chapter 4 决策树1.4', filename: '04-使用基尼系数进行划分.ipynb' },
      { title: 'Chapter 5 决策树1.5', filename: '05-CART和决策树超参数.ipynb' },
      { title: 'Chapter 6 决策树1.6', filename: '06-决策树解决回归问题.ipynb' },
      { title: 'Chapter 7 决策树1.7', filename: 'c07-对个别数据点特别敏感.ipynb' },
      { title: 'Chapter 8 线性回归2.1', filename: '01-简单线性回归.ipynb' },
      { title: 'Chapter 9 线性回归2.2', filename: '02-多元线性回归.ipynb' },
      { title: 'Chapter 10 线性回归2.3', filename: '03-sklearn中线性回归.ipynb' },
      { title: 'Chapter 11 线性回归2.4', filename: '04-线性回归的可解释性.ipynb' },
      { title: 'Chapter 12 逻辑回归2.5', filename: '09-多项式回归.ipynb' },
      { title: 'Chapter 13 梯度下降3.1', filename: '01-模拟梯度下降法.ipynb' },
      { title: 'Chapter 14 梯度下降3.2', filename: '02-线性回归模型中使用梯度下降法.ipynb' },
      { title: 'Chapter 15 梯度下降3.3', filename: '03-梯度下降法向量化(Boston房价).ipynb' },
      { title: 'Chapter 16 梯度下降3.4', filename: '04-随机梯度下降法(SGD).ipynb' },
      { title: 'Chapter 17 逻辑回归3.5', filename: '05-sklearn中梯度下降法.ipynb' },
      { title: 'Chapter 18 逻辑回归3.6', filename: '06-梯度的计算调试.ipynb' },
      { title: 'Chapter 19 逻辑回归3.7', filename: '07-牛顿法.ipynb' }
    ]
  },
  'dl': {
    title: '阶段 4：深度学习基础',
    basePath: '/docs/dl/',
    chapters: [
      { title: 'Chapter 1', filename: '109_卷积原理.ipynb' },
      { title: 'Chapter 2', filename: '110_卷积层.ipynb' },
      { title: 'Chapter 3', filename: '111_最大池化层.ipynb' },
      { title: 'Chapter 4', filename: '112_非线性激活.ipynb' },
      { title: 'Chapter 5', filename: '113_线性层及其他层.ipynb' },
      { title: 'Chapter 6', filename: '114_搭建小实战和Sequential使用.ipynb' },
      { title: 'Chapter 7', filename: '115_损失函数与反向传播.ipynb' },
      { title: 'Chapter 8', filename: '116_优化器.ipynb' },
      { title: 'Chapter 9', filename: '117_网络模型使用及修改.ipynb' },
      { title: 'Chapter 10', filename: '118_网络模型保存与读取.ipynb' },
      { title: 'Chapter 11', filename: '119_完整模型训练套路.ipynb' },
      { title: 'Chapter 12', filename: '120_利用GPU训练.ipynb' },
      { title: 'Chapter 13', filename: '121_完整模型验证套路.ipynb' },
      { title: 'Chapter 14', filename: '219_池化层.ipynb' },
      { title: 'Chapter 15', filename: '220_经典神经网络LeNet.ipynb' },
      { title: 'Chapter 16', filename: '221_深度卷积神经网络AlexNet.ipynb' },
      { title: 'Chapter 17', filename: '222_使用块的网络VGG.ipynb' },
      { title: 'Chapter 18', filename: '223_网络中的网络NiN.ipynb' },
      { title: 'Chapter 19', filename: '224_含并行连接的网络GoogLeNet.ipynb' },
      { title: 'Chapter 20', filename: '225_批量归一化.ipynb' },
      { title: 'Chapter 21', filename: '226_残差神经网络ResNet.ipynb' }
]
  }
}

// ================= 状态管理 =================
const currentCourse = ref(null)
const chapters = ref([])
const currentIndex = ref(0)
const currentChapter = computed(() => chapters.value[currentIndex.value] || {})

const mdHtmlContent = ref('')
const isLoading = ref(false)
const isNotebook = ref(false)
const notebookCells = ref([])

// ================= 核心加载逻辑 =================
const fetchMarkdown = async () => {
  if (!chapters.value.length) return
  
  isLoading.value = true
  const fileName = chapters.value[currentIndex.value].filename
  
  // 🌟 修复点1：使用 encodeURI 完美解决文件名带空格的问题
  const fileUrl = encodeURI(`${currentCourse.value.basePath}${fileName}`)
  
  try {
    const response = await fetch(fileUrl)
    if (!response.ok) throw new Error(`HTTP Error: ${response.status}`)
    
    const text = await response.text()

    if (fileName.endsWith('.ipynb')) {
      isNotebook.value = true
      notebookCells.value = [] // 重置内容
      
      let nbData;
      try {
        nbData = JSON.parse(text)
      } catch (e) {
        throw new Error('解析 JSON 失败，该文件可能不是标准的 Notebook 文件，或者路径请求到了一个 HTML 网页。')
      }
      
      // 🌟 修复点2：兼容多种 Jupyter 版本格式
      const cells = nbData.cells || (nbData.worksheets && nbData.worksheets[0].cells) || []
      
      const getSourceStr = (sourceObj) => {
        if (!sourceObj) return '';
        return Array.isArray(sourceObj) ? sourceObj.join('') : String(sourceObj);
      }

      notebookCells.value = cells.map(cell => {
        if (cell.cell_type === 'markdown') {
          return { type: 'markdown', content: marked.parse(getSourceStr(cell.source)) }
        } else if (cell.cell_type === 'code') {
          const sourceText = getSourceStr(cell.source)
          const outputs = (cell.outputs || []).map(out => {
            if (!out) return null;
            if (out.data) {
              if (out.data['text/plain']) return { type: 'text', content: getSourceStr(out.data['text/plain']) }
              if (out.data['image/png']) {
                const imgStr = getSourceStr(out.data['image/png']).replace(/\n/g, '');
                return { type: 'image', content: 'data:image/png;base64,' + imgStr }
              }
            }
            if (out.text) return { type: 'text', content: getSourceStr(out.text) }
            return null
          }).filter(Boolean)
          
          return { type: 'code', source: sourceText, outputs, execution_count: cell.execution_count }
        }
        return null
      }).filter(Boolean)

    } else {
      isNotebook.value = false
      mdHtmlContent.value = marked.parse(text)
    }

  } catch (error) {
    console.error('加载文件彻底失败:', error)
    isNotebook.value = false
    mdHtmlContent.value = `
      <div style="padding:20px; background:#fee2e2; color:#ef4444; border-radius:8px; text-align:left;">
        <h3 style="margin-top:0;">无法加载该章节内容</h3>
        <p>发生错误: <b>${error.message}</b></p>
        <p>尝试请求的路径: <code>${fileUrl}</code></p>
      </div>`
  } finally {
    isLoading.value = false
  }
}

const initCourse = () => {
  const courseId = route.params.courseId
  const courseData = courseDatabase[courseId]

  if (!courseData) {
    alert('未找到该课程！')
    router.push('/')
    return
  }

  currentCourse.value = courseData
  chapters.value = courseData.chapters
  
  // 🌟 修复核心 1：强制读取 URL 中的 chapter 参数
  const targetChapter = route.query.chapter
  
  if (targetChapter !== undefined && targetChapter !== null) {
    const idx = parseInt(targetChapter)
    // 确保提取出的数字没有越界
    if (idx >= 0 && idx < chapters.value.length) {
      currentIndex.value = idx
    } else {
      currentIndex.value = 0
    }
  } else {
    // URL 中没有传 chapter 参数，默认从 0 开始
    currentIndex.value = 0 
  }
  
  fetchMarkdown()
}

// ================= 生命周期与监听 =================
onMounted(() => {
  const userData = localStorage.getItem('user')
  if (!userData) {
    alert('请先登录后再查看课程内容！')
    router.push('/')
    return
  }
  initCourse()
})

watch(() => route.params.courseId, () => { 
  initCourse() 
})

watch(() => route.query.chapter, (newVal, oldVal) => { 
  // 只有当查询参数真的发生变化时才重新加载
  if (newVal !== oldVal) {
    initCourse() 
  }
})

watch(currentIndex, () => { 
  fetchMarkdown() 
})

const scrollToTop = () => window.scrollTo({ top: 0, behavior: 'smooth' })
const goToChapter = (index) => { currentIndex.value = index; scrollToTop() }
const prevChapter = () => { if (currentIndex.value > 0) { currentIndex.value--; scrollToTop() } }
const nextChapter = () => { if (currentIndex.value < chapters.value.length - 1) { currentIndex.value++; scrollToTop() } }
</script>

<style scoped>
/* ================= 整体布局 ================= */
.course-reader-wrapper { display: flex; width: 100%; max-width: 1400px; margin: 0 auto; min-height: calc(100vh - 65px); background-color: transparent; }

/* ================= 左侧目录侧边栏 ================= */
.course-sidebar { width: 320px; flex-shrink: 0; border-right: 1px solid #e2e8f0; background-color: rgba(255, 255, 255, 0.5); display: flex; flex-direction: column; position: sticky; top: 65px; height: calc(100vh - 65px); overflow-y: auto; }
.course-sidebar::-webkit-scrollbar { width: 6px; }
.course-sidebar::-webkit-scrollbar-thumb { background-color: #cbd5e1; border-radius: 4px; }
.sidebar-header { padding: 24px; border-bottom: 1px solid #e2e8f0; }
.sidebar-header h2 { font-size: 1.2rem; font-weight: 800; color: #1e293b; margin: 0 0 8px 0; text-align: left; }
.progress-text { font-size: 0.85rem; color: #64748b; margin: 0; text-align: left; }
.chapter-list { display: flex; flex-direction: column; padding: 16px 12px; }
.chapter-item { display: flex; align-items: flex-start; gap: 12px; padding: 10px 12px; text-decoration: none; border-radius: 8px; color: #475569; transition: all 0.2s; text-align: left; }
.chapter-item:hover { background-color: rgba(241, 245, 249, 0.8); }
.chapter-item.is-active { background-color: #e0f2fe; color: #0284c7; font-weight: 600; }
.chapter-num { font-size: 0.8rem; background: #e2e8f0; color: #64748b; min-width: 20px; height: 20px; display: flex; justify-content: center; align-items: center; border-radius: 50%; margin-top: 2px; }
.is-active .chapter-num { background: #0284c7; color: white; }
.chapter-title { font-size: 0.95rem; line-height: 1.4; }

/* ================= 右侧主内容区 ================= */
.course-content { flex: 1; padding: 40px 80px; max-width: 1000px; box-sizing: border-box; text-align: left; }
.content-header { margin-bottom: 30px; text-align: left; }
.breadcrumb { font-size: 0.9rem; color: #1890ff; font-weight: 500; }
.markdown-body { min-height: 60vh; width: 100%; overflow-x: hidden; }
.markdown-body h1 { font-size: 2.2rem; font-weight: 800; color: #1e293b; margin-bottom: 30px; padding-bottom: 10px; border-bottom: 1px solid #e2e8f0; text-align: left; }
.loading-state { display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 100px 0; color: #94a3b8; }
.spinner { width: 40px; height: 40px; border: 4px solid #f3f3f3; border-top: 4px solid #3498db; border-radius: 50%; animation: spin 1s linear infinite; margin-bottom: 16px; }
@keyframes spin { 0% { transform: rotate(0deg); } 100% { transform: rotate(360deg); } }

/* ================= Markdown 左对齐防溢出 ================= */
.custom-md-style :deep(h2), .custom-md-style :deep(h3), .custom-md-style :deep(h4) { text-align: left; color: #1e293b; }
.custom-md-style :deep(h2) { font-size: 1.6rem; margin-top: 2em; margin-bottom: 1em; border-bottom: 1px solid #e2e8f0; padding-bottom: 0.3em; }
.custom-md-style :deep(h3) { font-size: 1.3rem; margin-top: 1.5em; margin-bottom: 0.8em; }
.custom-md-style :deep(p), .custom-md-style :deep(li) { text-align: left; line-height: 1.8; color: #334155; font-size: 1.05rem; word-wrap: break-word; word-break: break-all; }
.custom-md-style :deep(p) { margin-bottom: 1.2em; }
.custom-md-style :deep(ul), .custom-md-style :deep(ol) { margin-bottom: 1.2em; padding-left: 1.5em; }
.custom-md-style :deep(li) { margin-bottom: 0.5em; }
.custom-md-style :deep(code) { background-color: #f1f5f9; padding: 0.2em 0.4em; border-radius: 4px; color: #ef4444; font-family: monospace; font-size: 0.9em; word-break: break-word; }
.custom-md-style :deep(pre) { background-color: #1e293b; color: #f8fafc; padding: 16px; border-radius: 8px; overflow-x: auto; max-width: 100%; margin-bottom: 1.5em; }
.custom-md-style :deep(pre code) { background-color: transparent; color: inherit; padding: 0; font-size: 0.95em; word-break: normal; white-space: pre; }
.custom-md-style :deep(blockquote) { border-left: 4px solid #cbd5e1; margin: 0 0 1.5em 0; padding: 0.5em 1em; background-color: rgba(241, 245, 249, 0.5); color: #64748b; border-radius: 0 8px 8px 0; }
.custom-md-style :deep(img) { max-width: 100%; height: auto; border-radius: 8px; margin: 1em 0; }
.custom-md-style :deep(table) { width: 100%; border-collapse: collapse; margin-bottom: 1.5em; overflow-x: auto; display: block; }
.custom-md-style :deep(th), .custom-md-style :deep(td) { border: 1px solid #e2e8f0; padding: 12px 16px; text-align: left; }
.custom-md-style :deep(th) { background-color: rgba(241, 245, 249, 0.8); color: #1e293b; font-weight: 600; }

/* ================= Jupyter Notebook 专属样式 ================= */
.notebook-render-box { display: flex; flex-direction: column; gap: 24px; }
.nb-cell { width: 100%; }
.nb-code-cell { border: 1px solid #e2e8f0; border-radius: 8px; overflow: hidden; background: #ffffff; }
.nb-input { display: flex; background-color: #f8fafc; padding: 12px; border-bottom: 1px solid #e2e8f0; }
.nb-prompt { font-family: monospace; color: #3b82f6; min-width: 60px; text-align: right; padding-right: 12px; user-select: none; font-size: 0.9rem; padding-top: 2px; }
.out-prompt { color: #ef4444; }
.nb-input pre { margin: 0; padding: 0; background: transparent; flex: 1; overflow-x: auto; }
.nb-input code { font-family: Consolas, Monaco, "Courier New", monospace; color: #1e293b; font-size: 0.95rem; white-space: pre; text-align: left;}
.nb-outputs { display: flex; flex-direction: column; }
.nb-output-item { display: flex; padding: 12px; border-bottom: 1px dashed #e2e8f0; }
.nb-output-item:last-child { border-bottom: none; }
.nb-out-text { margin: 0; padding: 0; font-family: Consolas, monospace; font-size: 0.9rem; color: #334155; white-space: pre-wrap; word-break: break-all; flex: 1; text-align: left;}
.nb-out-image { max-width: 100%; height: auto; border-radius: 4px; background: white; }

/* ================= 底部翻页控制器 ================= */
.pagination-footer { display: flex; justify-content: space-between; margin-top: 60px; padding-top: 30px; border-top: 1px solid #e2e8f0; }
.page-btn { display: flex; align-items: center; gap: 16px; background: rgba(255, 255, 255, 0.6); border: 1px solid #e2e8f0; padding: 16px 24px; border-radius: 12px; cursor: pointer; transition: all 0.2s; flex: 1; max-width: 48%; }
.page-btn:hover:not(:disabled) { border-color: #1890ff; box-shadow: 0 4px 12px rgba(24, 144, 255, 0.1); color: #1890ff; background: white; }
.page-btn:disabled { opacity: 0.5; cursor: not-allowed; background: transparent; }
.page-btn.next-btn { justify-content: flex-end; }
.btn-text { display: flex; flex-direction: column; text-align: left; }
.btn-text.text-right { text-align: right; }
.btn-text .label { font-size: 0.85rem; color: #94a3b8; margin-bottom: 4px; }
.btn-text .title { font-size: 1rem; font-weight: 600; color: #334155; }
.page-btn:hover:not(:disabled) .title { color: #1890ff; }

/* 响应式 */
@media (max-width: 1024px) { .course-content { padding: 40px; } }
@media (max-width: 768px) { .course-reader-wrapper { flex-direction: column; } .course-sidebar { width: 100%; height: auto; position: static; max-height: 300px; border-right: none; border-bottom: 1px solid #e2e8f0; } .pagination-footer { flex-direction: column; gap: 16px; } .page-btn { max-width: 100%; } }
</style>