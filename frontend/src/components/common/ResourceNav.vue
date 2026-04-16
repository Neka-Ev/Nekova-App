<!-- src/components/ResourceNav.vue -->
<template>
  <div class="carousel-section">
    <!-- 背景装饰光斑 -->
    <div class="bg-glow center-glow"></div>

    <!-- 🌟 新增：相关网站推荐 标题 -->
    <h2 class="section-title">相关网站推荐</h2>

    <!-- 整个容器区域：监听鼠标悬浮以显示按钮 -->
    <div class="carousel-container">
      
      <!-- 3D 场景视口 (绑定动态尺寸) -->
      <div class="scene" :style="{ width: cardWidth + 'px', height: cardHeight + 'px' }">
        <!-- 3D 旋转的圆柱体容器 -->
        <div 
          class="carousel-3d" 
          :style="{ transform: `translateZ(${-radius}px) rotateY(${currentAngle}deg)` }"
        >
          <!-- 竖向透明玻璃卡片 -->
          <div 
            class="glass-card" 
            v-for="(category, index) in floatingData" 
            :key="index"
            :style="{ 
              width: cardWidth + 'px', 
              height: cardHeight + 'px',
              transform: `rotateY(${index * theta}deg) translateZ(${radius}px)`,
              opacity: getCardOpacity(index)
            }"
          >
            <!-- 卡片头部标题 -->
            <div class="card-header">
              <img class="header-icon" :src="category.icon" :alt="category.title" />
              <h3 class="title">{{ category.title }}</h3>
            </div>
            
            <!-- 内部漂浮图标的区域 -->
            <div class="floating-area">
              <a 
                v-for="(site, sIndex) in category.sites" 
                :key="sIndex"
                :href="site.url"
                target="_blank"
                class="floating-item"
                :style="{
                  left: site.left + '%',
                  top: site.top + '%',
                  animationDuration: site.duration + 's',
                  animationDelay: site.delay + 's'
                }"
              >
                <!-- 气泡主体 -->
                <div class="bubble" :style="{ backgroundColor: getBgColor(site.name) }">
                  <img v-if="site.logo" :src="site.logo" :alt="site.name" />
                  <span v-else>{{ site.name.charAt(0) }}</span>
                </div>
                <!-- 网站名称标签 -->
                <div class="bubble-label">{{ site.name }}</div>
              </a>
            </div>
          </div>
        </div>
      </div>

      <!-- 左侧切换按钮 -->
      <button class="nav-btn prev-btn" @click="rotateCarousel(-1)">
        <svg viewBox="0 0 24 24" width="28" height="28" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" fill="none"><polyline points="15 18 9 12 15 6"></polyline></svg>
      </button>

      <!-- 右侧切换按钮 -->
      <button class="nav-btn next-btn" @click="rotateCarousel(1)">
        <svg viewBox="0 0 24 24" width="28" height="28" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" fill="none"><polyline points="9 18 15 12 9 6"></polyline></svg>
      </button>

    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import aiIcon from '../../assets/icons/robot.svg'       
import chatIcon from '../../assets/icons/AI.svg'      
import docIcon from '../../assets/icons/book-line.svg'       
import devIcon from '../../assets/icons/tools.svg'       
import drawIcon from '../../assets/icons/paint.svg'   
const cardWidth = 500;  // 卡片宽度
const cardHeight = 700; // 卡片高度

// 基础颜色算法
const getBgColor = (name) => {
  const colors =['#e8f3ff', '#fff0e6', '#e6f7ff', '#f6ffed', '#fff1f0', '#f9f0ff', '#e6fffb', '#f0f5ff']
  let hash = 0
  for (let i = 0; i < name.length; i++) hash = name.charCodeAt(i) + ((hash << 5) - hash)
  return colors[Math.abs(hash) % colors.length]
}

const resourceData =[
  {
    title: '学术AI', 
    icon: aiIcon,
    sites:[
      { name: 'ChatGPT 指南', url: 'https://oai.oooai.cc/list/#/register?inviter=PCJVFH' },
      { name: 'Gemini 指南', url: 'https://chat.hopeai.cc/list/#/register?inviter=H8389H' },
      { name: '免费学术搜索', url: 'https://qiewenpaper.com/zh?utm_source=keyan' },
      { name: 'Lab4AI', url: 'https://www.lab4ai.cn/register?agentID=user-NiDAdBLWQK' },
      { name: 'Flowith', url: 'https://flowith.io/?inv=YANWEB' },
      { name: '论文生成', url: 'https://ibiling.cn/paper?from=kypaper' },
      { name: '英文润色', url: 'https://paperpal.cn/?utm_source=yanweb' },
      { name: '讯飞写作', url: 'https://turbodesk.xfyun.cn/?channelid=aitool31' }]
  },
  {
    title: 'AI智能助手', 
    icon: chatIcon, 
    sites:[
      { name: 'DeepSeek', url: 'https://chat.deepseek.com/' },
      { name: '科创助手', url: 'https://super.cqvip.com/scientificTool/chat?invite=yanweb' },
      { name: 'AskManyAI', url: 'https://askmany.cn/login?i=c18638ff' },
      { name: '讯飞星辰', url: 'https://agent.xfyun.cn/home?ch=xcagent-aitool30' },
      { name: 'Openclaw', url: 'https://openclaw.cc/' },
      { name: 'Coze(扣子)', url: 'https://www.coze.cn/' },
      { name: '边界AI', url: 'https://www.yanweb.top/yyai8' },
      { name: 'AskGo AI', url: 'https://askgo.ai/' }]
  },
  {
    title: '文献', 
    icon: docIcon,
    sites:[
      { name: '知网', url: 'https://www.cnki.net/' },
      { name: '维普期刊', url: 'https://qikan.cqvip.com/' },
      { name: '万方数据', url: 'https://www.wanfangdata.com.cn/index.html' },
      { name: 'Nature', url: 'https://www.nature.com/' },
      { name: '超星期刊', url: 'https://qikan.chaoxing.com/' },
      { name: 'ScienceDirect', url: 'https://www.sciencedirect.com/' },
      { name: 'ACM', url: 'https://dl.acm.org/' },
      { name: 'ChinaXiv', url: 'https://chinaxiv.org/home.htm' }]
  },
  {
    title: '开发工具', 
    icon: devIcon, 
    sites:[
      { name: 'Trae', url: 'https://www.trae.cn/' },
      { name: '代码小浣熊', url: 'https://www.xiaohuanxiong.com/login?utm_source=blmay23' },
      { name: '文心快码', url: 'https://comate.baidu.com/zh?inviteCode=8vuoybpt' },
      { name: '通义灵码', url: 'https://lingma.aliyun.com/lingma' },
      { name: 'CodeGeeX', url: 'https://www.yanweb.top/codegeex' }]
  },
  {
    title: '绘图工具', 
    icon: drawIcon, 
    sites:[
      { name: 'Orign绘图', url: 'https://www.originlab.com/' },
      { name: 'MedPeer科研绘图', url: 'https://product.medpeer.cn/' },
      { name: 'ProcessOn思维导图', url: 'https://www.processon.com/' },
      { name: 'boardmix思维导图', url: 'https://boardmix.cn/' },
      { name: '万兴绘图', url: 'https://www.edrawsoft.cn/' },
      { name: 'CNS绘图', url: 'https://cnsknowall.com/' }]
  }
]

// 🌟 新增：预定义 8 个分散的百分比坐标位，避免重合
const presetPositions =[
  { left: 10, top: 5 },   // 左上
  { left: 65, top: 12 },  // 右上
  { left: 35, top: 28 },  // 中上
  { left: 5,  top: 50 },  // 左中
  { left: 68, top: 48 },  // 右中
  { left: 35, top: 68 },  // 中下
  { left: 15, top: 82 },  // 左下
  { left: 62, top: 80 }   // 右下
];

const floatingData = ref(
  resourceData.map(category => {
    // 每次遍历一个卡片时，打乱预定义坐标的顺序
    const shuffledPositions = [...presetPositions].sort(() => Math.random() - 0.5);
    
    return {
      ...category,
      sites: category.sites.map((site, index) => ({
        ...site,
        // 取出打乱后的安全坐标，并加上一点微小的随机偏移(±2.5%)，让它看起来更自然
        left: shuffledPositions[index].left + (Math.random() * 5 - 2.5),
        top: shuffledPositions[index].top + (Math.random() * 5 - 2.5),
        duration: Math.random() * 4 + 4,
        delay: Math.random() * -5
      }))
    }
  })
)

const totalCards = floatingData.value.length
const theta = 360 / totalCards
const radius = Math.round((cardWidth / 2) / Math.tan(Math.PI / totalCards)) + 80 

const currentAngle = ref(0)
const selectedIndex = ref(0)

const rotateCarousel = (direction) => {
  currentAngle.value -= direction * theta
  selectedIndex.value = (selectedIndex.value + direction) % totalCards
  if (selectedIndex.value < 0) {
    selectedIndex.value += totalCards
  }
}

const getCardOpacity = (index) => {
  return index === selectedIndex.value ? 1 : 0.6
}
const handleKeyDown = (event) => {
  // 【核心防冲突】：如果用户正在 AI 聊天框里打字，或者在其他输入框里输入，忽略方向键！
  // 否则用户在聊天打字按左右键移动光标时，背后的轮播图会跟着疯狂乱转
  const activeTag = event.target.tagName
  if (activeTag === 'INPUT' || activeTag === 'TEXTAREA') {
    return
  }

  // 监听左方向键
  if (event.key === 'ArrowLeft') {
    event.preventDefault() // 阻止页面默认滚动
    rotateCarousel(-1)
  } 
  // 监听右方向键
  else if (event.key === 'ArrowRight') {
    event.preventDefault() // 阻止页面默认滚动
    rotateCarousel(1)
  }
}

// 组件挂载时，把键盘监听器绑定到整个浏览器窗口上
onMounted(() => {
  window.addEventListener('keydown', handleKeyDown)
})

// 组件销毁时，必须移除监听器，防止切换页面后报错或内存泄漏
onUnmounted(() => {
  window.removeEventListener('keydown', handleKeyDown)
})

</script>

<style scoped>
.carousel-section {
  position: relative;
  width: 100%;       /* 铺满全屏宽度 */
  max-width: none;   /* 移除最大宽度限制，防止大屏下被截断 */
  margin: 60px 0;    /* 上下边距保持，左右为 0 */
  padding: 40px 0;
}

/* 🌟 新增标题样式 */
.section-title {
  text-align: center;
  font-size: 2rem;
  font-weight: 500;
  color: #333;
  margin-top: 0;
  margin-bottom: 30px;
  font-family: serif; /* 保持与上方“为什么选择Nekova”的字体一致感 */
  position: relative;
  z-index: 10;
}

.bg-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(120px);
  z-index: -1;
  opacity: 0.7; 
}
.center-glow {
  width: 500px; height: 500px;
  background: radial-gradient(circle, #89f7fe 0%, #66a6ff 100%);
  top: 50%; left: 50%;
  transform: translate(-50%, -50%);
}

.carousel-container {
  position: relative;
  width: 100%;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 20px 0; 
}

.scene {
  perspective: 1600px; 
  position: relative;
  margin: 20px 0;
}

.carousel-3d {
  width: 100%;
  height: 100%;
  position: absolute;
  transform-style: preserve-3d;
  transition: transform 0.8s cubic-bezier(0.25, 1, 0.5, 1);
}

.glass-card {
  position: absolute;
  left: 0;
  top: 0;
  background: rgba(255, 255, 255, 0.4); 
  backdrop-filter: blur(16px); 
  -webkit-backdrop-filter: blur(16px);
  border: 1px solid rgba(255, 255, 255, 0.6);
  border-radius: 24px; 
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.1);
  display: flex;
  flex-direction: column;
  padding: 30px; 
  transition: opacity 0.8s ease;
}

.glass-card[style*="opacity: 0.6"] {
  pointer-events: none;
}
.glass-card[style*="opacity: 1"] {
  pointer-events: auto;
}

.card-header {
  display: flex;
  align-items: center;
  margin-bottom: 24px;
  z-index: 2;
}
.card-header .header-icon { 
  width: 32px;       
  height: 32px;      
  margin-right: 15px; 
  object-fit: contain; 
}

.card-header .title { font-size: 1.4rem; font-weight: 600; color: #1a1a1a; margin: 0; }

.floating-area {
  flex: 1;
  position: relative;
  width: 100%;
}

.floating-item {
  position: absolute;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-decoration: none;
  animation: float-irregular infinite ease-in-out alternate;
  transition: z-index 0.1s;
}

.floating-item:hover {
  animation-play-state: paused;
  z-index: 10;
}

.bubble {
  width: 58px;  
  height: 58px; 
  border-radius: 50%;
  display: flex;
  justify-content: center;
  align-items: center;
  box-shadow: 0 6px 14px rgba(0, 0, 0, 0.1);
  font-size: 1.5rem; 
  font-weight: bold;
  color: #555;
  transition: transform 0.3s, box-shadow 0.3s;
  border: 3px solid rgba(255, 255, 255, 0.9); 
}
.bubble img { width: 100%; height: 100%; border-radius: 50%; object-fit: cover; }

.floating-item:hover .bubble {
  transform: scale(1.15);
  box-shadow: 0 10px 25px rgba(0, 0, 0, 0.2);
}

.bubble-label {
  margin-top: 8px;
  font-size: 0.85rem;
  color: #333;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(8px);
  padding: 6px 12px;
  border-radius: 14px;
  white-space: nowrap;
  box-shadow: 0 4px 10px rgba(0,0,0,0.08);
  pointer-events: none; 
}
.floating-item:hover .bubble-label {
  color: #1890ff;
  font-weight: 600;
}

.nav-btn {
  position: absolute;
  top: 50%;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.95);
  border: 1px solid rgba(0, 0, 0, 0.05);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.15);
  display: flex;
  justify-content: center;
  align-items: center;
  cursor: pointer;
  color: #333;
  z-index: 100;
  
  opacity: 0;
  visibility: hidden;
  transition: all 0.4s cubic-bezier(0.25, 1, 0.5, 1);
}

.prev-btn { left: calc(50% - 430px); transform: translateY(-50%) translateX(-20px); }
.next-btn { right: calc(50% - 430px); transform: translateY(-50%) translateX(20px); }

.carousel-container:hover .nav-btn {
  opacity: 1;
  visibility: visible;
  transform: translateY(-50%) translateX(0);
}

.nav-btn:hover {
  background: #ffffff;
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.25);
  transform: translateY(-50%) scale(1.1) !important; 
}

@keyframes float-irregular {
  0% { transform: translate(0, 0) rotate(0deg); }
  33% { transform: translate(15px, -18px) rotate(3deg); }
  66% { transform: translate(-10px, 12px) rotate(-3deg); }
  100% { transform: translate(8px, -24px) rotate(2deg); }
}
</style>