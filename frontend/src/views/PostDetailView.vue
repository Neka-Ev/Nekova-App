<template>
  <div class="zhihu-layout">
    <!-- 加入 v-if 确保数据加载完再渲染，防止报错 -->
    <main class="main-content" v-if="post">
      <button class="btn-back-community" @click="goBackToForum">
        <svg viewBox="0 0 24 24" width="18" height="18" stroke="currentColor" stroke-width="2" fill="none">
          <line x1="19" y1="12" x2="5" y2="12"></line>
          <polyline points="12 19 5 12 12 5"></polyline>
        </svg>
        <span>返回社区</span>
      </button>
      
      <!-- ================= 帖子正文卡片 ================= -->
      <article class="post-detail-card">
        <h1 class="detail-title">{{ post.title }}</h1>
        
        <div class="author-bar">
          <div class="author-info">
            <div
              class="avatar avatar-wrap"
              @mouseenter="hoverCardKey = 'post-author'"
              @mouseleave="hoverCardKey = null"
            >
              <button class="avatar-btn" @click.stop="goToUserProfile(post.authorId)">
                <img v-if="resolveAvatarUrl(post.avatarUrl)" :src="resolveAvatarUrl(post.avatarUrl)" alt="avatar" class="avatar-img" />
                <span v-else>{{ post.authorName.charAt(0).toUpperCase() }}</span>
              </button>
              <div v-if="hoverCardKey === 'post-author'" class="hover-card-wrap">
                <UserHoverCard
                  :user-id="post.authorId"
                  :visible="hoverCardKey === 'post-author'"
                  :fallback-nickname="post.authorName"
                  :fallback-avatar-url="post.avatarUrl"
                />
              </div>
            </div>
            <div class="author-meta">
              <div class="author-name-row">
                <span class="author-name">{{ post.authorName }}</span>
              </div>
              <span class="author-bio">{{ post.authorRole === 'DEVELOPER' ? '全栈开发者' : 'AI 学习者' }}</span>
            </div>
          </div>
          <!-- 关注按钮 (暂留前端交互，后续配合关注接口完善) -->
          <button 
            v-if="post.authorId !== currentUserId"
            class="btn-follow" 
            :class="{ 'is-followed': post.isFollowed }" 
            @click="toggleFollow"
          >
            {{ post.isFollowed ? '已关注' : '+ 关注' }}
          </button>
        </div>

        <div class="detail-body">
          <p>{{ post.content }}</p>
          <div v-if="getPostImages(post).length > 0" class="detail-image-grid">
            <img
              v-for="(img, idx) in getPostImages(post)"
              :key="`detail-img-${idx}`"
              :src="resolveContentImageUrl(img)"
              alt="post-image"
              class="detail-image-item"
              @click="openPostImageViewer(idx)"
            />
          </div>
        </div>

        <div class="publish-meta">{{ formatPublishMeta(post.createdAt, post.authorIpLocation) }}</div>

        <!-- 底部交互操作栏 -->
        <div class="action-bar">
          <!-- 点赞按钮 -->
          <button class="btn-agree" :class="{ 'is-agreed': post.isLiked }" @click="toggleLike">
            <span class="triangle-up"></span>
            {{ post.isLiked ? '已赞同' : '赞同' }} {{ post.likeCount }}
          </button>
          
          <!-- 跳到评论区 -->
          <button class="btn-text" @click="focusComment">
            <svg viewBox="0 0 24 24" width="18" height="18" stroke="currentColor" stroke-width="2" fill="none"><path d="M21 11.5a8.38 8.38 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-.9L3 21l1.9-5.7a8.38 8.38 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.38 8.38 0 0 1 3.8-.9h.5a8.48 8.48 0 0 1 8 8v.5z"></path></svg>
            {{ post.commentCount }} 条评论
          </button>

          <!-- 收藏按钮 -->
          <button class="btn-text" :class="{ 'is-collected': post.isCollected }" @click="toggleCollect">
            <svg viewBox="0 0 24 24" width="18" height="18" stroke="currentColor" stroke-width="2" :fill="post.isCollected ? 'currentColor' : 'none'"><path d="M19 21l-7-5-7 5V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2z"></path></svg>
            {{ post.isCollected ? '已收藏' : '收藏' }}
          </button>

          <button
            v-if="post.authorId === currentUserId"
            class="btn-text btn-delete"
            @click="deleteCurrentPost"
          >
            删除帖子
          </button>
        </div>
      </article>

      <!-- ================= 评论区卡片 ================= -->
      <div class="comments-card" id="comment-section">
        <h3 class="comments-title">{{ comments.length }} 条评论</h3>

        <div v-if="replyTarget" class="reply-target-bar">
          正在回复 {{ replyTarget.authorName }}
          <button class="btn-cancel-reply" @click="clearReplyTarget">取消</button>
        </div>
        
        <div class="comment-input-box">
          <input 
            v-model="newComment" 
            type="text" 
            class="comment-input" 
            :placeholder="replyTarget ? `回复 ${replyTarget.authorName}...` : '写下你的评论...'" 
            @keyup.enter="submitComment"
          >
          <button class="btn-submit-comment" :disabled="!newComment.trim() || isSubmitting" @click="submitComment">
            {{ isSubmitting ? '发布中' : '发布' }}
          </button>
        </div>

        <div class="comment-list">
          <div v-if="comments.length === 0" style="text-align: center; color: #8590a6; padding: 20px 0;">
            还没有人评论，快来抢沙发~
          </div>
          
          <div v-for="comment in comments" :key="comment.id" class="comment-item" @click="setReplyTarget(comment)">
            <div
              class="comment-avatar avatar-wrap"
              @mouseenter="hoverCardKey = `comment-${comment.id}`"
              @mouseleave="hoverCardKey = null"
            >
              <button class="avatar-btn" @click.stop="goToUserProfile(comment.authorId)">
                <img v-if="resolveAvatarUrl(comment.avatarUrl)" :src="resolveAvatarUrl(comment.avatarUrl)" alt="comment-avatar" class="avatar-img" />
                <span v-else>{{ comment.authorName.charAt(0).toUpperCase() }}</span>
              </button>
              <div v-if="hoverCardKey === `comment-${comment.id}`" class="hover-card-wrap">
                <UserHoverCard
                  :user-id="comment.authorId"
                  :visible="hoverCardKey === `comment-${comment.id}`"
                  :fallback-nickname="comment.authorName"
                  :fallback-avatar-url="comment.avatarUrl"
                />
              </div>
            </div>
            <div class="comment-main">
              <div class="comment-header">
                <span class="comment-author">{{ comment.authorName }}</span>
                <span class="comment-ip">IP属地：{{ formatIpLocation(comment.authorIpLocation) }}</span>
                <span class="comment-time">{{ new Date(comment.createdAt).toLocaleString() }}</span>
                <button
                  v-if="comment.authorId && comment.authorId !== currentUserId"
                  class="btn-comment-follow"
                  :class="{ 'is-followed': comment.isFollowed }"
                  :disabled="followLoadingIds.has(Number(comment.authorId))"
                  @click.stop="toggleCommentAuthorFollow(comment)"
                >
                  {{ comment.isFollowed ? '已关注' : '+ 关注' }}
                </button>
                <button
                  v-if="Number(comment.authorId) === Number(currentUserId)"
                  class="btn-comment-delete"
                  @click.stop="deleteComment(comment)"
                >
                  删除
                </button>
              </div>
              <div v-if="comment.replyToName" class="comment-reply-meta">回复 {{ comment.replyToName }}</div>
              <div class="comment-content">{{ comment.displayContent || comment.content }}</div>
            </div>
          </div>
        </div>
      </div>
    </main>

    <!-- 加载骨架/提示 -->
    <div v-else style="text-align: center; padding-top: 100px; color: #8590a6; font-size: 1.1rem;">
      正在加载数据...
    </div>

    <ImageOverlayViewer
      :visible="imageViewerVisible"
      :images="imageViewerImages"
      :initial-index="imageViewerIndex"
      @close="closeImageViewer"
    />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import axios from 'axios'
import { trackEvent, flushTelemetryQueue } from '../services/userTelemetryService'
import { toggleFollow as toggleFollowApi, fetchFollowingIdSet } from '../services/followService'
import UserHoverCard from '../components/common/UserHoverCard.vue'
import ImageOverlayViewer from '../components/common/ImageOverlayViewer.vue'
import { resolveMediaUrl } from '../services/mediaUrlService'

const API_BASE = '/api'
const route = useRoute()
const router = useRouter()

// ===== 状态管理 =====
const post = ref(null)
const comments = ref([])
const newComment = ref('')
const isSubmitting = ref(false)
const followedAuthorIds = ref(new Set())
const followLoadingIds = ref(new Set())
const hoverCardKey = ref(null)
const replyTarget = ref(null)
const imageViewerVisible = ref(false)
const imageViewerImages = ref([])
const imageViewerIndex = ref(0)

// 动态获取当前登录的用户ID
const currentUserStr = localStorage.getItem('user')
const currentUserId = currentUserStr ? JSON.parse(currentUserStr).id : null

// ===== 生命周期 =====
onMounted(() => {
  fetchPostDetail()
  fetchComments()
})

// ===== 核心方法 =====

// 1. 获取帖子详情 (带上 currentUserId 用于查点赞/收藏状态)
const fetchPostDetail = async () => {
  try {
    const url = currentUserId 
      ? `${API_BASE}/posts/${route.params.id}?userId=${currentUserId}`
      : `${API_BASE}/posts/${route.params.id}`
      
    const res = await axios.get(url)
    post.value = res.data
    trackEvent('forum_post_detail_view', {
      postId: Number(route.params.id),
      postAuthorId: post.value.authorId,
      source: 'post_detail',
    })
    flushTelemetryQueue()
    // 如果后端没传 isFollowed，前端初始化一个避免报错
    if (post.value.isFollowed === undefined) {
      post.value.isFollowed = false
    }
  } catch (error) {
    console.error('加载帖子失败', error)
  }
}

// 2. 获取评论列表
const fetchComments = async () => {
  try {
    const res = await axios.get(`${API_BASE}/comments/post/${route.params.id}`)
    comments.value = (res.data || []).map((item) => {
      const parsed = parseReplyContent(item.content)
      return {
        ...item,
        isFollowed: false,
        replyToName: parsed.replyToName,
        displayContent: parsed.displayContent,
      }
    })
    await syncCommentFollowState()
  } catch (error) {
    console.error('加载评论失败', error)
  }
}

const parseReplyContent = (content) => {
  const text = String(content || '')
  const match = text.match(/^\s*回复@([^：:\n]{1,30})[：:]\s*/)
  if (!match) {
    return { replyToName: '', displayContent: text }
  }
  return {
    replyToName: match[1].trim(),
    displayContent: text.replace(/^\s*回复@([^：:\n]{1,30})[：:]\s*/, ''),
  }
}

const setReplyTarget = (comment) => {
  if (!currentUserId || !comment?.id) return
  replyTarget.value = {
    id: comment.id,
    authorId: comment.authorId,
    authorName: comment.authorName,
  }
}

const clearReplyTarget = () => {
  replyTarget.value = null
}

const syncCommentFollowState = async () => {
  if (!currentUserId || comments.value.length === 0) return
  try {
    const followingSet = await fetchFollowingIdSet(currentUserId)
    followedAuthorIds.value = followingSet
    comments.value = comments.value.map((item) => {
      const authorId = Number(item.authorId)
      const isFollowed = Number.isFinite(authorId) && followingSet.has(authorId)
      return { ...item, isFollowed }
    })
  } catch (error) {
    console.error('同步评论关注状态失败', error)
  }
}

// 3. 发布真实评论
const submitComment = async () => {
  if (!newComment.value.trim()) return
  if (!currentUserId) {
    alert('请先登录再发表评论！')
    return
  }

  isSubmitting.value = true
  try {
    const trimmed = newComment.value.trim()
    const composedContent = replyTarget.value?.authorName
      ? `回复@${replyTarget.value.authorName}：${trimmed}`
      : trimmed

    await axios.post(`${API_BASE}/comments`, {
      postId: route.params.id,
      authorId: currentUserId,
      content: composedContent
    })
    trackEvent('forum_comment_create', {
      postId: Number(route.params.id),
      commentLength: trimmed.length,
    })
    flushTelemetryQueue()
    newComment.value = ''
    clearReplyTarget()
    fetchComments() // 重新拉取评论
    post.value.commentCount++ // 更新界面的评论数字
  } catch (error) {
    console.error('评论发布失败', error)
    alert('评论失败，请检查后端状态')
  } finally {
    isSubmitting.value = false
  }
}

// 4. 切换点赞状态
const toggleLike = async () => {
  if (!currentUserId) {
    alert('请先登录再操作！')
    return
  }
  try {
    const res = await axios.post(`${API_BASE}/posts/${route.params.id}/like`, {
      userId: currentUserId
    })
    post.value.isLiked = res.data
    // 本地修改数字，省去重新拉取全量数据的网络开销
    if (res.data === true) {
      post.value.likeCount++
      trackEvent('forum_post_like', {
        postId: Number(route.params.id),
        action: 'like',
      })
      flushTelemetryQueue()
    } else {
      post.value.likeCount--
    }
  } catch (error) {
    console.error('点赞请求失败', error)
  }
}

// 5. 切换收藏状态
const toggleCollect = async () => {
  if (!currentUserId) {
    alert('请先登录再操作！')
    return
  }
  try {
    const res = await axios.post(`${API_BASE}/posts/${route.params.id}/collect`, {
      userId: currentUserId
    })
    post.value.isCollected = res.data
  } catch (error) {
    console.error('收藏请求失败', error)
  }
}

const toggleFollow = async () => {
  if (!currentUserId) {
    alert('请先登录再操作！')
    return
  }
  
  // 防呆设计：不能自己关注自己
  if (currentUserId === post.value.authorId) {
    alert('不能关注自己哦~')
    return
  }

  try {
    post.value.isFollowed = await toggleFollowApi(currentUserId, post.value.authorId)
  } catch (error) {
    console.error('关注请求失败', error)
    alert('操作失败，请检查网络或后端')
  }
}

const toggleCommentAuthorFollow = async (comment) => {
  if (!currentUserId) {
    alert('请先登录再操作！')
    return
  }

  const targetAuthorId = Number(comment.authorId)
  if (!Number.isFinite(targetAuthorId) || targetAuthorId === currentUserId) {
    return
  }

  const loading = new Set(followLoadingIds.value)
  loading.add(targetAuthorId)
  followLoadingIds.value = loading

  try {
    const isFollowed = await toggleFollowApi(currentUserId, targetAuthorId)
    const nextFollowed = new Set(followedAuthorIds.value)
    if (isFollowed) nextFollowed.add(targetAuthorId)
    else nextFollowed.delete(targetAuthorId)
    followedAuthorIds.value = nextFollowed

    comments.value = comments.value.map((item) =>
      Number(item.authorId) === targetAuthorId ? { ...item, isFollowed } : item
    )
  } catch (error) {
    console.error('评论作者关注请求失败', error)
    alert('操作失败，请稍后重试')
  } finally {
    const done = new Set(followLoadingIds.value)
    done.delete(targetAuthorId)
    followLoadingIds.value = done
  }
}

// 辅助方法：点击评论按钮滚动并聚焦到输入框
const focusComment = () => {
  const input = document.querySelector('.comment-input')
  if (input) {
    input.focus()
    input.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }
}

const resolveAvatarUrl = (url) => {
  return resolveMediaUrl(url)
}

const resolveContentImageUrl = (url) => {
  return resolveMediaUrl(url)
}

const getPostImages = (postData) => {
  const images = Array.isArray(postData?.imageUrls) ? postData.imageUrls : []
  return images.filter(Boolean)
}

const openPostImageViewer = (index) => {
  const images = getPostImages(post.value).map(resolveContentImageUrl).filter(Boolean)
  imageViewerImages.value = images
  imageViewerIndex.value = Number(index) || 0
  imageViewerVisible.value = images.length > 0
}

const closeImageViewer = () => {
  imageViewerVisible.value = false
}

const goToUserProfile = (userId) => {
  const id = Number(userId)
  if (!Number.isFinite(id) || id <= 0) return
  router.push(`/user-center/${id}`)
}

const goBackToForum = () => {
  router.push('/forum')
}

const formatIpLocation = (value) => {
  const text = (value || '').trim()
  return text || '未知'
}

const formatPublishMeta = (createdAt, ipLocation) => {
  const location = formatIpLocation(ipLocation)
  if (!createdAt) return `发布于 未知时间 · ${location}`

  const date = new Date(createdAt)
  if (Number.isNaN(date.getTime())) return `发布于 未知时间 · ${location}`

  const pad = (value) => String(value).padStart(2, '0')
  const year = date.getFullYear()
  const month = pad(date.getMonth() + 1)
  const day = pad(date.getDate())
  const hour = pad(date.getHours())
  const minute = pad(date.getMinutes())
  return `发布于 ${year}年${month}月${day}日 ${hour}:${minute} · ${location}`
}

const deleteCurrentPost = async () => {
  if (!currentUserId || !post.value?.id) {
    alert('请先登录再操作！')
    return
  }
  if (!confirm('确认删除这篇帖子吗？删除后将无法恢复。')) {
    return
  }
  try {
    await axios.delete(`${API_BASE}/posts/${post.value.id}`, {
      params: { userId: currentUserId },
    })
    alert('帖子已删除')
    router.push('/forum')
  } catch (error) {
    console.error('删除帖子失败', error)
    alert('删除失败，请稍后重试')
  }
}

const deleteComment = async (comment) => {
  if (!currentUserId || !comment?.id) {
    alert('请先登录再操作！')
    return
  }
  if (Number(comment.authorId) !== Number(currentUserId)) {
    return
  }
  if (!confirm('确认删除这条评论吗？')) {
    return
  }

  try {
    await axios.delete(`${API_BASE}/comments/${comment.id}`, {
      params: { userId: currentUserId },
    })
    comments.value = comments.value.filter((item) => item.id !== comment.id)
    if (post.value?.commentCount > 0) {
      post.value.commentCount -= 1
    }
  } catch (error) {
    console.error('删除评论失败', error)
    alert('删除失败，请稍后重试')
  }
}
</script>

<style scoped>
/* 知乎经典底色：浅灰背景 */
.zhihu-layout {
  background-color: #f6f6f6;
  min-height: 100vh;
  padding: 80px 0 60px 0;
  color: #121212;
  font-family: -apple-system, BlinkMacSystemFont, "Helvetica Neue", "PingFang SC", "Microsoft YaHei", sans-serif;
}

.main-content {
  max-width: 700px; /* 知乎正文区较窄，适合阅读 */
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.btn-back-community {
  align-self: flex-start;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: none;
  background: transparent;
  color: #64748b;
  font-size: 0.92rem;
  padding: 6px 2px;
  cursor: pointer;
}

.btn-back-community:hover {
  color: #056de8;
}

/* 统一的白色卡片样式 */
.post-detail-card, .comments-card {
  background-color: #ffffff;
  border-radius: 4px; /* 知乎几乎不用大圆角 */
  box-shadow: 0 1px 3px rgba(18, 18, 18, 0.1);
  padding: 24px;
}

/* 帖子头部 */
.detail-title {
  font-size: 1.5rem;
  font-weight: 600;
  line-height: 1.4;
  margin: 0 0 20px 0;
}

/* 作者栏 */
.author-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.author-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar {
  width: 40px; height: 40px;
  background-color: #f6f6f6;
  border-radius: 50%;
  display: flex; justify-content: center; align-items: center;
  font-weight: bold; color: #444; font-size: 1.2rem;
  overflow: hidden;
}

.avatar-wrap {
  position: relative;
}

.avatar-btn {
  width: 100%;
  height: 100%;
  border: none;
  background: transparent;
  padding: 0;
  cursor: pointer;
}

.hover-card-wrap {
  position: absolute;
  top: 44px;
  left: 0;
  z-index: 25;
}

.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.author-meta { display: flex; flex-direction: column; }
.author-name-row { display: flex; align-items: center; gap: 8px; }
.author-name { font-weight: 600; font-size: 1rem; }
.author-bio { font-size: 0.85rem; color: #8590a6; margin-top: 2px; }

/* 关注按钮 */
.btn-follow {
  background-color: #056de8; /* 知乎蓝 */
  color: white;
  border: none;
  padding: 8px 16px;
  border-radius: 4px;
  font-size: 0.9rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}
.btn-follow:hover { background-color: #045bb2; }
.btn-follow.is-followed {
  background-color: #f6f6f6;
  color: #8590a6;
}

/* 正文 */
.detail-body {
  font-size: 1.05rem;
  line-height: 1.8;
  color: #121212;
  margin-bottom: 30px;
  white-space: pre-wrap; /* 保持换行格式 */
}

.detail-image-grid {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin-top: 14px;
  align-items: flex-start;
}

.detail-image-item {
  width: 60%;
  height: auto;
  object-fit: contain;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  cursor: zoom-in;
}

.publish-meta {
  margin-top: -10px;
  margin-bottom: 16px;
  color: #94a3b8;
  font-size: 0.8rem;
}

@media (max-width: 900px) {
  .detail-image-item {
    width: 80%;
  }
}

/* 底部操作栏 */
.action-bar {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-top: 20px;
}

/* 知乎特色的赞同按钮 */
.btn-agree {
  display: flex; align-items: center; gap: 6px;
  background-color: #e5f2ff; /* 极浅蓝 */
  color: #056de8;
  border: none;
  padding: 8px 12px;
  border-radius: 4px;
  font-size: 0.95rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}
.btn-agree:hover { background-color: #d4e8ff; }
.btn-agree.is-agreed {
  background-color: #056de8;
  color: white;
}
.triangle-up {
  width: 0; height: 0;
  border-left: 5px solid transparent; border-right: 5px solid transparent;
  border-bottom: 7px solid currentColor;
}

/* 文字按钮 (评论、收藏) */
.btn-text {
  display: flex; align-items: center; gap: 6px;
  background: none; border: none;
  color: #8590a6; font-size: 0.95rem;
  cursor: pointer; padding: 0; transition: color 0.2s;
}
.btn-text:hover { color: #555; }
.btn-text.is-collected { color: #056de8; }
.btn-text.btn-delete { color: #d14b3f; }
.btn-text.btn-delete:hover { color: #b63b30; }

/* ================= 评论区 ================= */
.comments-title { font-size: 1.1rem; font-weight: 600; margin: 0 0 20px 0; border-bottom: 1px solid #f0f2f7; padding-bottom: 12px; }

.reply-target-bar {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  margin: 0 0 12px;
  padding: 6px 10px;
  border-radius: 999px;
  background: #eef4ff;
  color: #1d4ed8;
  font-size: 0.84rem;
}

.btn-cancel-reply {
  border: none;
  background: transparent;
  color: #64748b;
  cursor: pointer;
  font-size: 0.8rem;
}

.btn-cancel-reply:hover { color: #334155; }

.comment-input-box {
  display: flex; gap: 12px; margin-bottom: 30px;
}
.comment-input {
  flex: 1; padding: 10px 16px;
  border: 1px solid #ebebeb; border-radius: 4px;
  background-color: #f6f6f6; font-size: 0.95rem;
  transition: all 0.2s;
}
.comment-input:focus { background-color: white; border-color: #056de8; outline: none; box-shadow: 0 0 0 1px #056de8; }
.btn-submit-comment {
  background-color: #056de8; color: white; border: none; padding: 0 20px; border-radius: 4px; cursor: pointer; font-weight: 600; transition: background 0.2s;
}
.btn-submit-comment:hover { background-color: #045bb2; }
.btn-submit-comment:disabled { background-color: #8590a6; cursor: not-allowed; opacity: 0.5; }

.comment-list { display: flex; flex-direction: column; }
.comment-item {
  display: flex; gap: 12px; padding: 16px 0; border-bottom: 1px solid #f0f2f7;
  cursor: pointer;
}
.comment-item:last-child { border-bottom: none; }
.comment-avatar {
  width: 32px; height: 32px; background-color: #f6f6f6; border-radius: 50%;
  display: flex; justify-content: center; align-items: center; color: #444; font-weight: bold; flex-shrink: 0;
  overflow: hidden;
}
.comment-main { flex: 1; }
.comment-header { display: flex; align-items: center; gap: 12px; margin-bottom: 6px; }
.comment-author { font-weight: 600; font-size: 0.95rem; }
.comment-ip {
  font-size: 0.76rem;
  color: #64748b;
  background: #eef2f7;
  border-radius: 999px;
  padding: 2px 8px;
}
.comment-time { color: #8590a6; font-size: 0.85rem; }
.btn-comment-delete {
  margin-left: 8px;
  border: none;
  background: transparent;
  color: #d14b3f;
  font-size: 0.8rem;
  cursor: pointer;
}
.btn-comment-delete:hover { color: #b63b30; }
.btn-comment-follow {
  margin-left: auto;
  background: rgba(5,109,232,0.1);
  color: #056de8;
  border: none;
  border-radius: 4px;
  padding: 4px 10px;
  font-size: 0.8rem;
  cursor: pointer;
}
.btn-comment-follow.is-followed {
  background: #f0f2f7;
  color: #8590a6;
}
.btn-comment-follow:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.comment-content { font-size: 0.95rem; line-height: 1.6; color: #121212; white-space: pre-wrap; }
.comment-reply-meta {
  margin-bottom: 4px;
  font-size: 0.82rem;
  color: #60a5fa;
}
</style>