<template>
  <section ref="sectionRef" class="community-section" :class="{ 'is-visible': isVisible }">
    <div class="feature-heading-wrap" :class="{ 'is-visible': isVisible }">
      <h2 class="feature-heading">思想互联，轻松社交</h2>
    </div>

    <div class="community-card-container profile-card-container">
      <div class="content-text panel-left align-left">
        <div class="title-group">
          <div class="dynamic-row">
            <span class="dynamic-text">{{ currentWord }}</span>
            <span class="cursor-green">|</span>
          </div>
          <h3 class="static-title community-green">个人中心与关注互动</h3>
        </div>
        <p class="description">
          在个人中心，你可以快速查看<strong>头像、头图、IP 属地、邮箱与教育经历</strong>等核心信息。<br>社区内的关注功能让你<strong>轻松连接</strong>志同道合的学习伙伴，第一时间获取他们的动态更新与分享内容。
        </p>
      </div>

      <div class="content-visual panel-right">
        <div class="profile-preview-window">
          <div class="preview-top-cover"></div>

          <div class="preview-user-row">
            <img class="preview-avatar" src="../../assets/default-images/avatars/vivian.png" alt="avatar" />
            <div class="preview-user-meta">
              <div class="preview-name">Neka</div>
              <div class="preview-intro">热爱学习与分享的 AI 探索者</div>
            </div>
            <button class="preview-follow-btn" :class="{ followed: isFollowedPreview }" type="button">
              {{ isFollowedPreview ? '已关注' : '+ 关注' }}
            </button>
          </div>

          <div class="preview-profile-fields">
            <div>IP 属地：陕西</div>
            <div>邮箱：mxneka@qq.com</div>
            <div>教育经历：长安大学</div>
          </div>

          <div class="demo-cursor demo-cursor--follow" :class="{ 'is-target': followPhase >= 1, 'is-click': followPhase === 2 }"></div>
        </div>
      </div>
    </div>

    <div class="community-card-container forum-card-container">
      <div class="content-text panel-left align-left">
        <div class="title-group compact">
          <h3 class="static-title community-green">头像悬浮概要一眼可读</h3>
        </div>
        <p class="description">
          社区帖子，学习中心排行榜支持<strong>头像悬浮查看概要卡</strong>，快速了解对方昵称、头图、简介与邮箱。
        </p>
      </div>

      <div class="content-visual panel-right">
        <div class="forum-preview-window">
          <div class="forum-head">
            <span class="forum-title">社区帖子预览</span>
            <span class="forum-live-dot"></span>
          </div>

          <div class="forum-body">
            <div class="forum-post-card">
              <div class="post-author-row">
                <img class="post-avatar" src="../../assets/default-images/avatars/avatar-2.svg" alt="author" />
                <div>
                  <div class="post-author">Nova</div>
                  <div class="post-meta">3 分钟前</div>
                </div>
              </div>

              <div class="post-content">最近大家在 AI 助手联动学习中心时，都怎么设计“自动跳转 + 分析反馈”的文案呢？</div>
            </div>

            <transition name="hover-fade">
              <div v-if="showHoverCardPreview" class="mini-hover-card">
                <div class="mini-hover-cover"></div>
                <div class="mini-hover-content">
                  <img class="mini-hover-avatar" src="../../assets/default-images/avatars/avatar-2.svg" alt="avatar" />
                  <div class="mini-hover-meta">
                    <div class="mini-hover-name">Nova</div>
                    <div class="mini-hover-email">nova@nekova.ai</div>
                    <div class="mini-hover-bio">专注 AI 工程化与交互体验优化。</div>
                  </div>
                </div>
              </div>
            </transition>

            <div class="demo-cursor demo-cursor--avatar" :class="{ 'is-target': hoverPhase >= 1, 'is-click': hoverPhase === 2 }"></div>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'

const words = ['界面简洁的', '轻反馈的', '协作友好的']
const currentWord = ref('')
let wordIndex = 0
let charIndex = 0
let isDeleting = false
let typeTimeoutId = null

const sectionRef = ref(null)
const isVisible = ref(false)
const hasCentered = ref(false)
let sectionObserver = null

const followPhase = ref(0)
const hoverPhase = ref(0)
const isFollowedPreview = computed(() => followPhase.value === 2)
const showHoverCardPreview = computed(() => hoverPhase.value === 2)

let followTimerId = null
let hoverTimerId = null

const typeEffect = () => {
  const fullWord = words[wordIndex]
  currentWord.value = isDeleting ? fullWord.substring(0, charIndex - 1) : fullWord.substring(0, charIndex + 1)
  isDeleting ? charIndex-- : charIndex++

  let speed = isDeleting ? 90 : 180
  if (!isDeleting && charIndex === fullWord.length) {
    isDeleting = true
    speed = 1400
  } else if (isDeleting && charIndex === 0) {
    isDeleting = false
    wordIndex = (wordIndex + 1) % words.length
    speed = 400
  }

  typeTimeoutId = setTimeout(typeEffect, speed)
}

const playFollowPreview = () => {
  followPhase.value = 0
  followTimerId = setTimeout(() => {
    followPhase.value = 1
    followTimerId = setTimeout(() => {
      followPhase.value = 2
      followTimerId = setTimeout(playFollowPreview, 1800)
    }, 900)
  }, 800)
}

const playHoverPreview = () => {
  hoverPhase.value = 0
  hoverTimerId = setTimeout(() => {
    hoverPhase.value = 1
    hoverTimerId = setTimeout(() => {
      hoverPhase.value = 2
      hoverTimerId = setTimeout(playHoverPreview, 2000)
    }, 850)
  }, 900)
}

onMounted(() => {
  typeEffect()
  playFollowPreview()
  playHoverPreview()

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
  clearTimeout(typeTimeoutId)
  clearTimeout(followTimerId)
  clearTimeout(hoverTimerId)
  if (sectionObserver && sectionRef.value) {
    sectionObserver.unobserve(sectionRef.value)
  }
})
</script>

<style scoped>
.community-section {
  width: 100%;
  max-width: 1200px;
  margin: 8rem auto;
  padding: 0 2rem;
  background: transparent;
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

.community-card-container {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 4rem;
  padding-left: 5%;
  opacity: 0;
  transform: translateY(24px);
  transition: transform 0.55s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.55s ease;
}

.community-section.is-visible .community-card-container {
  opacity: 1;
  transform: translateY(0);
}

.forum-card-container {
  margin-top: 2.8rem;
  transition-delay: 0.08s;
}

.panel-left,
.panel-right {
  opacity: 0;
  transition: transform 0.7s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.7s ease;
}

.panel-left {
  transform: translateX(-40px);
}

.panel-right {
  transform: translateX(40px);
}

.community-section.is-visible .panel-left,
.community-section.is-visible .panel-right {
  opacity: 1;
  transform: translateX(0);
}

.content-text {
  flex: 1.1;
  display: flex;
  flex-direction: column;
}

.align-left {
  align-items: flex-start;
  text-align: left;
}

.content-visual {
  flex: 0.95;
  display: flex;
  justify-content: center;
}

.title-group {
  margin-bottom: 1.2rem;
}

.title-group.compact {
  margin-bottom: 0.9rem;
}

.dynamic-row {
  font-size: 2rem;
  color: #2c3650;
  min-height: 2.7rem;
  display: flex;
  align-items: center;
  font-weight: 800;
}

.dynamic-text {
  background: linear-gradient(135deg, #db23c1, #6d2ebb);
  background-clip: text;
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.cursor-green {
  margin-left: 5px;
  color: #10b981;
  animation: blink 0.8s infinite;
}

.static-title {
  margin: 0;
  font-size: 2.1rem;
  font-weight: 800;
}

.community-green {
  color: #10b981;
}

.description {
  font-size: 1.05rem;
  color: #53657d;
  line-height: 1.75;
  max-width: 510px;
}

.profile-preview-window,
.forum-preview-window {
  width: min(470px, 100%);
  border-radius: 16px;
  border: 1px solid #dfe8f6;
  background: #fff;
  box-shadow: 0 18px 40px rgba(15, 23, 42, 0.14);
  overflow: hidden;
  position: relative;
}

.preview-top-cover {
  height: 84px;
  background: linear-gradient(135deg, #eadcfd, #905bea);
}

.preview-user-row {
  margin-top: -24px;
  padding: 0 14px 10px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.preview-avatar {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  border: 2px solid #fff;
  object-fit: cover;
  background: #f1f5f9;
}

.preview-user-meta {
  min-width: 0;
  flex: 1;
}

.preview-name {
  font-size: 13px;
  font-weight: 700;
  color: #14345a;
}

.preview-intro {
  font-size: 11px;
  color: #5f7591;
  margin-top: 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.preview-follow-btn {
  border: 1px solid #86efac;
  background: #ecfdf5;
  color: #15803d;
  border-radius: 999px;
  padding: 4px 10px;
  font-size: 11px;
  font-weight: 700;
}

.preview-follow-btn.followed {
  border-color: #a3e635;
  background: #f7fee7;
  color: #3f6212;
}

.preview-profile-fields {
  padding: 0 14px 14px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 12px;
  color: #3f5c7a;
}

.forum-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  background: #f3f8ff;
  border-bottom: 1px solid #e6edf8;
}

.forum-title {
  font-size: 12px;
  color: #214266;
  font-weight: 700;
}

.forum-live-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #22c55e;
  box-shadow: 0 0 0 6px rgba(34, 197, 94, 0.12);
}

.forum-body {
  min-height: 220px;
  padding: 12px;
  background: #f9fbfe;
  position: relative;
}

.forum-post-card {
  background: #fff;
  border: 1px solid #dde7f5;
  border-radius: 12px;
  padding: 10px;
}

.post-author-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.post-avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  object-fit: cover;
}

.post-author {
  font-size: 13px;
  color: #163a66;
  font-weight: 700;
}

.post-meta {
  margin-top: 2px;
  font-size: 11px;
  color: #6a7f98;
}

.post-content {
  margin-top: 10px;
  font-size: 12px;
  color: #36516f;
  line-height: 1.6;
}

.mini-hover-card {
  position: absolute;
  top: 46px;
  left: 62px;
  width: 250px;
  border: 1px solid #dce8fb;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 10px 28px rgba(26, 54, 93, 0.2);
  overflow: hidden;
  z-index: 3;
}

.mini-hover-cover {
  height: 66px;
  background: linear-gradient(135deg, #dbeafe, #bfdbfe);
}

.mini-hover-content {
  display: flex;
  gap: 10px;
  padding: 10px;
}

.mini-hover-avatar {
  width: 46px;
  height: 46px;
  border-radius: 8px;
  object-fit: cover;
  background: #f3f6fb;
}

.mini-hover-meta {
  min-width: 0;
}

.mini-hover-name {
  font-weight: 700;
  color: #18325a;
  font-size: 13px;
}

.mini-hover-email {
  margin-top: 2px;
  color: #4b6384;
  font-size: 12px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.mini-hover-bio {
  margin-top: 6px;
  color: #5f7592;
  font-size: 12px;
  line-height: 1.4;
}

.demo-cursor {
  position: absolute;
  width: 14px;
  height: 14px;
  border-radius: 50%;
  border: 2px solid #22c55e;
  background: rgba(34, 197, 94, 0.22);
  box-shadow: 0 0 0 6px rgba(34, 197, 94, 0.12);
  transition: top 0.7s cubic-bezier(0.22, 1, 0.36, 1), left 0.7s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.25s ease;
  pointer-events: none;
  z-index: 4;
}

.demo-cursor--follow {
  top: 142px;
  left: 214px;
}

.demo-cursor--follow.is-target {
  top: 80px;
  left: 420px;
}

.demo-cursor--avatar {
  top: 168px;
  left: 300px;
}

.demo-cursor--avatar.is-target {
  top: 36px;
  left: 30px;
}

.demo-cursor.is-click {
  box-shadow: 0 0 0 10px rgba(34, 197, 94, 0.18);
}

.hover-fade-enter-active,
.hover-fade-leave-active {
  transition: opacity 0.28s ease, transform 0.28s ease;
}

.hover-fade-enter-from,
.hover-fade-leave-to {
  opacity: 0;
  transform: translateY(8px);
}

@keyframes blink {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0;
  }
}

@media (max-width: 768px) {
  .community-card-container {
    flex-direction: column;
    gap: 2rem;
    padding-left: 0;
  }

  .align-left {
    align-items: center;
    text-align: center;
  }

  .profile-preview-window,
  .forum-preview-window {
    width: 100%;
  }

  .mini-hover-card {
    left: 16px;
    width: calc(100% - 32px);
  }
}
</style>