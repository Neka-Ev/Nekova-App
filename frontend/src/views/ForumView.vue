<template>
  <div class="forum-container">
    <!-- 1. Header 部分 -->
    <header class="forum-header">
      <div class="header-left">
        <h1 class="forum-title">AI 炼丹社区</h1>
        <p class="forum-subtitle">探索、分享、与开发者们共同成长</p>
      </div>
      <div class="header-right">
        <button class="btn-create-post" @click="openPostModal">
          <svg viewBox="0 0 24 24" width="20" height="20" stroke="currentColor" stroke-width="2" fill="none"><line x1="12" y1="5" x2="12" y2="19"></line><line x1="5" y1="12" x2="19" y2="12"></line></svg>
          发布新帖
        </button>
      </div>
    </header>

    <!-- 2. 搜索与频道控制 -->
    <div class="forum-controls">
      <nav class="channel-tabs">
        <button 
          :class="['tab-item', { active: activeTab === 'recommend' }]" 
          @click="changeTab('recommend')"
        >推荐区</button>
        <button 
          :class="['tab-item', { active: activeTab === 'follow' }]" 
          @click="changeTab('follow')"
        >关注</button>
      </nav>

      <div class="search-tools">
        <div class="search-bar">
          <svg class="search-icon" viewBox="0 0 24 24" width="18" height="18" stroke="currentColor" stroke-width="2" fill="none"><circle cx="11" cy="11" r="8"></circle><line x1="21" y1="21" x2="16.65" y2="16.65"></line></svg>
          <input
            v-model="searchQuery"
            type="text"
            placeholder="搜索帖子标题或内容..."
            @keyup.enter="fetchPosts"
          >
        </div>
        <button class="btn-filter" @click="openFilterPanel">
          <svg viewBox="0 0 24 24" width="14" height="14" stroke="currentColor" stroke-width="2" fill="none"><path d="M3 4h18l-7 8v6l-4 2v-8z"></path></svg>
          筛选
        </button>
        <span v-if="hasActiveFilters" class="filter-summary">{{ filterSummary }}</span>
      </div>
    </div>

    <!-- 3. 排序工具栏 -->
    <div class="filter-bar">
      <div class="sort-options">
        <span :class="{ active: sortBy === 'latest' }" @click="changeSort('latest')">最新发布</span>
        <span class="divider">|</span>
        <span :class="{ active: sortBy === 'likes' }" @click="changeSort('likes')">最多点赞</span>
        <span class="divider">|</span>
        <span :class="{ active: sortBy === 'bookmarks' }" @click="changeSort('bookmarks')">最多收藏</span>
      </div>
      <div class="post-count">共 {{ filteredPosts.length }} 篇帖子</div>
    </div>

    <!-- 4. 帖子列表主体 -->
    <main class="forum-main">
      <div class="post-list">
        <!-- 空状态提示 -->
        <div v-if="filteredPosts.length === 0" class="empty-state">
          <div class="empty-icon">📝</div>
          <p>{{ searchQuery ? '没有找到相关帖子' : '社区暂时还没有帖子，快来发布第一篇吧！' }}</p>
        </div>

        <!-- 帖子卡片 -->
        <div v-for="post in paginatedPosts" :key="post.id" class="post-card">
          <div class="post-meta">
            <div class="author-info">
              <div class="avatar">
                <button
                  class="avatar-btn"
                  @mouseenter="hoverCardKey = `post-${post.id}`"
                  @mouseleave="hoverCardKey = null"
                  @click.stop="goToUserProfile(post.authorId)"
                >
                  <img v-if="resolveAvatarUrl(post.avatarUrl)" :src="resolveAvatarUrl(post.avatarUrl)" alt="avatar" class="avatar-img" />
                  <span v-else>{{ post.authorName ? post.authorName.charAt(0).toUpperCase() : 'U' }}</span>
                </button>
                <div v-if="hoverCardKey === `post-${post.id}` && post.authorId" class="hover-card-wrap">
                  <UserHoverCard
                    :user-id="post.authorId"
                    :visible="hoverCardKey === `post-${post.id}`"
                    :fallback-nickname="post.authorName"
                    :fallback-avatar-url="post.avatarUrl"
                  />
                </div>
              </div>
              <span class="author-name">{{ post.authorName }}</span>
              <span class="post-time">{{ formatDate(post.createdAt) }}</span>
            </div>
            <span class="role-badge" :class="post.authorRole?.toLowerCase()">
              {{ getRoleLabel(post.authorRole) }}
            </span>
          </div>

          <div class="post-content" @click="goToDetail(post.id)">
            <h2 class="post-title">{{ post.title }}</h2>
            <!-- 如果没有 snippet，兜底截取 content -->
            <p class="post-snippet">{{ post.snippet || (post.content ? post.content.substring(0,100) + '...' : '') }}</p>
            <div v-if="getPostImages(post).length > 0" class="post-image-preview-row">
              <img
                v-for="(img, imgIndex) in getPostImages(post)"
                :key="`${post.id}-img-${imgIndex}`"
                :src="resolveContentImageUrl(img)"
                alt="post-preview"
                class="post-preview-image"
                :class="`image-count-${Math.min(getPostImages(post).length, 3)}`"
                    @click.stop="openImageViewer(getPostImages(post), imgIndex)"
              >
            </div>
          </div>

          <!-- 底部操作区 (知乎风) -->
          <div class="post-actions">
            <!-- 点赞数展示（主页不提供点赞交互） -->
            <div class="action-btn like-btn like-readonly">
              <svg viewBox="0 0 24 24" width="16" height="16" stroke="currentColor" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round">
                <path d="M14 9V5a3 3 0 0 0-3-3l-4 9v11h11.28a2 2 0 0 0 2-1.7l1.38-9a2 2 0 0 0-2-2.3zM7 22H4a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2h3"></path>
              </svg>
              赞同 {{ post.likeCount || 0 }}
            </div>

            <button class="action-btn comment-btn" @click.stop="goToDetail(post.id)">
              <svg viewBox="0 0 24 24" width="16" height="16" stroke="currentColor" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round">
                <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"></path>
              </svg>
              {{ post.commentCount || 0 }} 条评论
            </button>

            <button
              v-if="isOwnPost(post)"
              class="action-btn delete-btn"
              @click.stop="deletePost(post)"
            >
              删除
            </button>
          </div>
        </div>

        <div v-if="filteredPosts.length > 0" class="pagination-wrap">
          <button class="page-btn" :disabled="currentPage <= 1" @click="goToPage(currentPage - 1)">上一页</button>
          <button
            v-for="page in visiblePages"
            :key="`page-${page}`"
            class="page-btn"
            :class="{ active: page === currentPage }"
            @click="goToPage(page)"
          >
            {{ page }}
          </button>
          <button class="page-btn" :disabled="currentPage >= totalPages" @click="goToPage(currentPage + 1)">下一页</button>

          <div class="page-jump">
            <span>跳转</span>
            <input v-model="jumpPageInput" type="number" min="1" :max="totalPages" @keyup.enter="jumpToPage">
            <button class="page-btn" @click="jumpToPage">前往</button>
          </div>
        </div>
      </div>
    </main>

    <!-- 5. 发帖弹窗 -->
    <div v-if="showPostModal" class="modal-overlay">
      <div class="modal-content">
        <h2>发布新帖子</h2>
        <input v-model="newPost.title" type="text" placeholder="请输入标题" class="form-input">
        <div class="post-image-upload">
          <button
            type="button"
            class="btn-upload-image"
            :disabled="isUploadingImage || !canUploadMoreImages"
            @click="triggerPostImageUpload"
          >
            {{ uploadImageBtnText }}
          </button>
          <input
            ref="postImageInputRef"
            type="file"
            accept="image/*"
            multiple
            class="hidden-file-input"
            :disabled="isUploadingImage || !canUploadMoreImages"
            @change="onSelectPostImages"
          >
        </div>
        <div v-if="newPost.imageUrls.length > 0" class="uploaded-image-list">
          <div v-for="(url, idx) in newPost.imageUrls" :key="`${url}-${idx}`" class="uploaded-image-item">
            <img :src="resolveContentImageUrl(url)" alt="post-image" class="uploaded-image-thumb" >
            <button type="button" class="btn-remove-uploaded" @click="removeUploadedImage(idx)">✕</button>
          </div>
        </div>
        <textarea v-model="newPost.content" placeholder="详细内容..." rows="8" class="form-input"></textarea>
        
        <div class="modal-actions">
          <button class="btn-cancel" @click="showPostModal = false">取消</button>
          <button class="btn-submit" @click="submitPost" :disabled="isSubmitting">
            {{ isSubmitting ? '发布中...' : '发布' }}
          </button>
        </div>
      </div>
    </div>

    <ImageOverlayViewer
      :visible="imageViewerVisible"
      :images="imageViewerImages"
      :initial-index="imageViewerIndex"
      @close="closeImageViewer"
    />

    <div v-if="showFilterPanel" class="filter-overlay" @click.self="closeFilterPanel">
      <div class="filter-panel">
        <h3 class="filter-title">筛选条件</h3>

        <div class="filter-group">
          <label>日期范围</label>
          <div class="date-range-row">
            <input v-model="draftFilters.startDate" type="date">
            <span>至</span>
            <input v-model="draftFilters.endDate" type="date">
          </div>
        </div>

        <div class="filter-group">
          <label>发布者身份</label>
          <div class="role-filter-row">
            <button
              v-for="role in roleFilterOptions"
              :key="`role-filter-${role.value}`"
              type="button"
              class="role-filter-btn"
              :class="[role.className, { active: draftFilters.roles.includes(role.value) }]"
              @click="toggleDraftRole(role.value)"
            >
              {{ role.label }}
            </button>
          </div>
        </div>

        <div class="filter-actions">
          <button class="btn-cancel" @click="closeFilterPanel">关闭</button>
          <button class="btn-clear-filter" @click="clearFilters">取消条件</button>
          <button class="btn-submit" @click="applyFilters">确定筛选</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, onMounted, watch } from 'vue'
import axios from 'axios'
import { useRouter, useRoute } from 'vue-router'
import UserHoverCard from '../components/common/UserHoverCard.vue'
import ImageOverlayViewer from '../components/common/ImageOverlayViewer.vue'
import { uploadUserMedia } from '../services/userMediaService'
import { resolveMediaUrl } from '../services/mediaUrlService'

const router = useRouter()
const route = useRoute()
const API_BASE = '/api' 
const MAX_POST_IMAGES = 3
const PAGE_SIZE = 5

const posts = ref([])
const showPostModal = ref(false)
const isSubmitting = ref(false)

const activeTab = ref('recommend')
const sortBy = ref('latest')
const searchQuery = ref('')
const hoverCardKey = ref(null)
const postImageInputRef = ref(null)
const isUploadingImage = ref(false)
const imageViewerVisible = ref(false)
const imageViewerImages = ref([])
const imageViewerIndex = ref(0)
const currentPage = ref(1)
const jumpPageInput = ref('')
const showFilterPanel = ref(false)
const appliedFilters = ref({
  startDate: '',
  endDate: '',
  roles: []
})
const draftFilters = ref({
  startDate: '',
  endDate: '',
  roles: []
})

const roleFilterOptions = [
  { value: 'DEVELOPER', label: '开发者', className: 'developer' },
  { value: 'LEARNER', label: '学习者', className: 'learner' },
  { value: 'RESEARCHER', label: '研究者', className: 'researcher' }
]

const newPost = ref({
  title: '',
  content: '',
  authorId: null,
  imageUrls: []
})

const canUploadMoreImages = computed(() => newPost.value.imageUrls.length < MAX_POST_IMAGES)
const uploadImageBtnText = computed(() => {
  const prefix = newPost.value.imageUrls.length > 0 ? '继续添加' : '+ 附上图片'
  return `${prefix} (最多${MAX_POST_IMAGES}张)`
})

const hasActiveFilters = computed(() => {
  const filters = appliedFilters.value
  return Boolean(filters.startDate || filters.endDate || filters.roles.length > 0)
})

const filterSummary = computed(() => {
  const filters = appliedFilters.value
  const parts = []
  if (filters.startDate || filters.endDate) {
    parts.push(`${filters.startDate || '不限'}~${filters.endDate || '不限'}`)
  }
  if (filters.roles.length > 0) {
    parts.push(filters.roles.map(getRoleLabel).join('/'))
  }
  return parts.join(' | ')
})

const filteredPosts = computed(() => {
  const filters = appliedFilters.value
  return posts.value.filter((post) => {
    if (filters.roles.length > 0 && !filters.roles.includes(post.authorRole)) {
      return false
    }

    const createdTime = Date.parse(post.createdAt || '')
    const hasCreatedTime = Number.isFinite(createdTime)

    if (filters.startDate) {
      const start = Date.parse(`${filters.startDate}T00:00:00`)
      if (!hasCreatedTime || createdTime < start) return false
    }

    if (filters.endDate) {
      const end = Date.parse(`${filters.endDate}T23:59:59`)
      if (!hasCreatedTime || createdTime > end) return false
    }

    return true
  })
})

const totalPages = computed(() => Math.max(1, Math.ceil(filteredPosts.value.length / PAGE_SIZE)))

const paginatedPosts = computed(() => {
  const start = (currentPage.value - 1) * PAGE_SIZE
  return filteredPosts.value.slice(start, start + PAGE_SIZE)
})

const visiblePages = computed(() => {
  const pages = []
  const start = Math.max(1, currentPage.value - 2)
  const end = Math.min(totalPages.value, currentPage.value + 2)
  for (let page = start; page <= end; page++) pages.push(page)
  return pages
})

// 获取当前登录用户 ID
const getCurrentUserId = () => {
  const userStr = localStorage.getItem('user')
  return userStr ? JSON.parse(userStr).id : null
}

// 1. 获取帖子 (支持搜索、分类、排序)
const fetchPosts = async () => {
  const currentUserId = getCurrentUserId()
  
  // 如果用户没登录却点击了“关注”页签，给予提示并切回推荐
  if (activeTab.value === 'follow' && !currentUserId) {
    alert('请先登录才能查看关注的动态！')
    activeTab.value = 'recommend'
    return
  }

try {
    const response = await axios.get(`${API_BASE}/posts`, {
      params: {
        tab: activeTab.value,   // 'recommend'
        sort: sortBy.value,
        q: searchQuery.value,
        userId: currentUserId  
      }
    });
    posts.value = response.data || [];
    currentPage.value = 1
  } catch (error) {
    console.error('获取帖子失败:', error);
  }
}

// 2. 提交帖子
const submitPost = async () => {
  if (!newPost.value.title.trim() || !newPost.value.content.trim()) {
    alert('标题和内容不能为空！')
    return
  }

  isSubmitting.value = true
  try {
    await axios.post(`${API_BASE}/posts`, newPost.value)
    
    showPostModal.value = false 
    newPost.value.title = ''
    newPost.value.content = ''
    newPost.value.imageUrls = []

    fetchPosts()
  } catch (error) {
    console.error('发布失败:', error)
    alert('发布失败，请检查后端服务是否开启')
  } finally {
    isSubmitting.value = false
  }
}

// 3. 打开弹窗逻辑
const openPostModal = () => {
  const userId = getCurrentUserId()
  if (!userId) {
    alert('请先登录后再发帖！')
    return
  }
  newPost.value.authorId = userId
  showPostModal.value = true
}

const triggerPostImageUpload = () => {
  if (!canUploadMoreImages.value || isUploadingImage.value) return
  postImageInputRef.value?.click()
}

const onSelectPostImages = async (event) => {
  const files = Array.from(event.target?.files || [])
  event.target.value = ''
  if (!files.length) return
  if (!canUploadMoreImages.value) {
    alert(`最多上传${MAX_POST_IMAGES}张图片`)
    return
  }
  const userId = getCurrentUserId()
  if (!userId) {
    alert('请先登录后再上传图片！')
    return
  }

  try {
    isUploadingImage.value = true
    const remain = MAX_POST_IMAGES - newPost.value.imageUrls.length
    const selected = files.slice(0, remain)

    for (const file of selected) {
      const url = await uploadUserMedia(userId, file, 'post')
      if (url) {
        newPost.value.imageUrls = [...newPost.value.imageUrls, url].slice(0, MAX_POST_IMAGES)
      }
    }
  } catch (error) {
    console.error('上传帖子图片失败', error)
    alert('图片上传失败，请稍后重试')
  } finally {
    isUploadingImage.value = false
  }
}

const removeUploadedImage = (index) => {
  newPost.value.imageUrls = newPost.value.imageUrls.filter((_, idx) => idx !== index)
}

const openImageViewer = (images, index) => {
  imageViewerImages.value = (images || []).map(resolveContentImageUrl).filter(Boolean)
  imageViewerIndex.value = Number(index) || 0
  imageViewerVisible.value = imageViewerImages.value.length > 0
}

const closeImageViewer = () => {
  imageViewerVisible.value = false
}

const openFilterPanel = () => {
  draftFilters.value = {
    startDate: appliedFilters.value.startDate,
    endDate: appliedFilters.value.endDate,
    roles: [...appliedFilters.value.roles]
  }
  showFilterPanel.value = true
}

const closeFilterPanel = () => {
  showFilterPanel.value = false
}

const toggleDraftRole = (role) => {
  const next = new Set(draftFilters.value.roles)
  if (next.has(role)) next.delete(role)
  else next.add(role)
  draftFilters.value.roles = Array.from(next)
}

const applyFilters = () => {
  const { startDate, endDate } = draftFilters.value
  if (startDate && endDate && startDate > endDate) {
    alert('开始日期不能晚于结束日期')
    return
  }

  appliedFilters.value = {
    startDate,
    endDate,
    roles: [...draftFilters.value.roles]
  }
  currentPage.value = 1
  closeFilterPanel()
}

const clearFilters = () => {
  appliedFilters.value = { startDate: '', endDate: '', roles: [] }
  draftFilters.value = { startDate: '', endDate: '', roles: [] }
  currentPage.value = 1
  closeFilterPanel()
}

const goToPage = (page) => {
  const nextPage = Number(page)
  if (!Number.isFinite(nextPage)) return
  currentPage.value = Math.max(1, Math.min(totalPages.value, nextPage))
}

const jumpToPage = () => {
  if (!jumpPageInput.value) return
  goToPage(Number(jumpPageInput.value))
  jumpPageInput.value = ''
}

const changeTab = (tab) => {
  activeTab.value = tab
  fetchPosts()
}

const changeSort = (sort) => {
  sortBy.value = sort
  fetchPosts()
}

const goToDetail = (postId) => {
  router.push(`/forum/post/${postId}`)
}

const goToUserProfile = (userId) => {
  const id = Number(userId)
  if (!Number.isFinite(id) || id <= 0) return
  router.push(`/user-center/${id}`)
}

const isOwnPost = (post) => {
  const currentUserId = Number(getCurrentUserId())
  return Number.isFinite(currentUserId) && currentUserId > 0 && currentUserId === Number(post?.authorId)
}

const deletePost = async (post) => {
  const currentUserId = getCurrentUserId()
  if (!currentUserId || !post?.id) {
    alert('请先登录再操作')
    return
  }
  if (!confirm('确认删除这篇帖子吗？删除后不可恢复。')) {
    return
  }
  try {
    await axios.delete(`${API_BASE}/posts/${post.id}`, { params: { userId: currentUserId } })
    posts.value = posts.value.filter((item) => item.id !== post.id)
  } catch (error) {
    console.error('删除帖子失败', error)
    alert('删除失败，请稍后重试')
  }
}

// 监听搜索框清空
watch(searchQuery, (newVal) => {
  if (newVal === '') fetchPosts()
})

watch(
  () => route.query.refresh,
  (refreshToken) => {
    if (refreshToken) fetchPosts()
  }
)

watch(filteredPosts, () => {
  if (currentPage.value > totalPages.value) {
    currentPage.value = totalPages.value
  }
})

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

const resolveAvatarUrl = (url) => {
  return resolveMediaUrl(url)
}

const resolveContentImageUrl = (url) => {
  return resolveMediaUrl(url)
}

const getPostImages = (post) => {
  const images = Array.isArray(post?.imageUrls) ? post.imageUrls : []
  return images.slice(0, MAX_POST_IMAGES)
}

const getRoleLabel = (role) => {
  if (role === 'DEVELOPER') return '开发者'
  if (role === 'RESEARCHER') return '研究者'
  return '学习者'
}

onMounted(fetchPosts)
</script>

<style scoped>
/* 你的样式完全保留并清理了多余代码 */
.forum-container { max-width: 900px; margin: 0 auto; padding: 40px 20px; color: #1e293b; font-family: sans-serif; }
.forum-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.forum-title { font-size: 2rem; font-weight: 800; margin: 0; }

.forum-controls { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; border-bottom: 1px solid #f1f5f9; }
.channel-tabs { display: flex; gap: 24px; }
.tab-item { background: none; border: none; padding: 12px 0; font-size: 1.1rem; color: #64748b; cursor: pointer; position: relative; transition: color 0.2s;}
.tab-item:hover { color: #1e293b; }
.tab-item.active { color: #056de8; font-weight: 700; }
.tab-item.active::after { content: ""; position: absolute; bottom: -1px; left: 0; width: 100%; height: 2px; background: #056de8; }

.search-tools { display: flex; align-items: center; gap: 8px; }
.search-bar { position: relative; width: 300px; }
.search-bar input { width: 100%; padding: 8px 12px 8px 36px; border-radius: 20px; border: 1px solid #e2e8f0; background: #f8fafc; outline: none; transition: border 0.2s;}
.search-bar input:focus { border-color: #056de8; background: #fff;}
.search-icon { position: absolute; left: 10px; top: 50%; transform: translateY(-50%); color: #94a3b8; }
.btn-filter {
  border: 1px solid #dbe3ef;
  border-radius: 20px;
  background: #fff;
  color: #334155;
  padding: 8px 12px;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  cursor: pointer;
}
.btn-filter:hover { border-color: #93c5fd; color: #1d4ed8; }
.filter-summary { font-size: 0.76rem; color: #64748b; max-width: 240px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

.filter-bar { display: flex; justify-content: space-between; margin-bottom: 20px; font-size: 0.9rem; color: #64748b; }
.sort-options { display: flex; gap: 12px; }
.sort-options span { cursor: pointer; transition: color 0.2s;}
.sort-options span:hover { color: #1e293b; }
.sort-options .active { color: #1e293b; font-weight: 600; }

.role-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 0.76rem;
  font-weight: 700;
  line-height: 1;
  border: 1px solid transparent;
  letter-spacing: 0.2px;
}

.role-badge.learner {
  color: #1d4ed8;
  background: rgba(59, 130, 246, 0.14);
  border-color: rgba(59, 130, 246, 0.32);
  box-shadow: 0 0 10px rgba(59, 130, 246, 0.25);
}

.role-badge.developer {
  color: #15803d;
  background: rgba(34, 197, 94, 0.14);
  border-color: rgba(34, 197, 94, 0.3);
  box-shadow: 0 0 10px rgba(34, 197, 94, 0.24);
}

.role-badge.researcher {
  color: #7e22ce;
  background: rgba(168, 85, 247, 0.15);
  border-color: rgba(168, 85, 247, 0.32);
  box-shadow: 0 0 10px rgba(168, 85, 247, 0.24);
}

.post-card { background: white; border: 1px solid #f1f5f9; border-radius: 8px; padding: 20px; margin-bottom: 16px; box-shadow: 0 2px 4px rgba(0,0,0,0.02); transition: box-shadow 0.2s;}
.post-card:hover { box-shadow: 0 6px 12px rgba(0,0,0,0.05); }
.author-info { display: flex; align-items: center; gap: 8px; margin-bottom: 12px; }
.avatar { width: 32px; height: 32px; border-radius: 4px; position: relative; }
.avatar-btn {
  width: 100%;
  height: 100%;
  border: none;
  border-radius: 4px;
  background: #e2e8f0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
  overflow: hidden;
  cursor: pointer;
  padding: 0;
}
.avatar-img { width: 100%; height: 100%; object-fit: cover; }
.hover-card-wrap {
  position: absolute;
  top: 38px;
  left: 0;
  z-index: 20;
}
.post-title { font-size: 1.25rem; font-weight: 700; margin: 8px 0; cursor: pointer; transition: color 0.2s;}
.post-content:hover .post-title { color: #056de8; }
.post-snippet { margin: 0; color: #475569; }
.post-image-preview-row {
  margin-top: 10px;
  display: flex;
  gap: 8px;
  justify-content: flex-start;
}
.post-preview-image {
  width: 96px;
  height: 64px;
  object-fit: cover;
  border-radius: 6px;
  border: 1px solid #e2e8f0;
  cursor: zoom-in;
}
.post-preview-image.image-count-2 {
  width: 82px;
  height: 56px;
}
.post-preview-image.image-count-3 {
  width: 72px;
  height: 48px;
}

/* ======== 底部操作区 (知乎风点赞) ======== */
.post-actions { display: flex; gap: 12px; margin-top: 16px; }
.action-btn {
  display: flex; align-items: center; gap: 6px;
  background: #f6f6f6; border: none; padding: 8px 14px;
  border-radius: 6px; font-size: 0.85rem; font-weight: 500;
  color: #8590a6; cursor: pointer;
  transition: all 0.2s;
}
.action-btn:hover { background: #ebebeb; color: #444; }
.action-btn:active { transform: scale(0.95); } /* 按压回馈 */
.delete-btn { color: #d14b3f; }
.delete-btn:hover { background: #fdecec; color: #b63b30; }

.like-readonly {
  cursor: default;
}

.like-readonly:hover {
  background: #f6f6f6;
  color: #8590a6;
}

.btn-create-post { background: #056de8; color: white; border: none; padding: 10px 20px; border-radius: 6px; cursor: pointer; display: flex; align-items: center; gap: 6px; font-weight: 600; transition: background 0.2s;}
.btn-create-post:hover { background: #045bb2; }

/* Modal 样式 */
.empty-state { text-align: center; padding: 80px 0; color: #8590a6; font-size: 1.1rem; }
.empty-icon { font-size: 3rem; margin-bottom: 12px; opacity: 0.5; }
.modal-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.5); display: flex; justify-content: center; align-items: center; z-index: 100; }
.modal-content { background: white; padding: 30px; border-radius: 8px; width: 500px; }
.form-input { width: 100%; margin-bottom: 15px; padding: 10px; border: 1px solid #ddd; border-radius: 4px; box-sizing: border-box; outline: none; }
.form-input:focus { border-color: #056de8; }
.post-image-upload { margin-bottom: 10px; }
.btn-upload-image {
  border: 1px dashed #94a3b8;
  background: #f8fafc;
  color: #334155;
  border-radius: 6px;
  padding: 8px 12px;
  cursor: pointer;
}
.btn-upload-image:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}
.hidden-file-input { display: none; }
.uploaded-image-list {
  display: flex;
  gap: 10px;
  margin: 0 0 14px;
}
.uploaded-image-item {
  width: 96px;
  height: 64px;
  position: relative;
  border-radius: 6px;
  overflow: hidden;
  border: 1px solid #e2e8f0;
}
.uploaded-image-thumb {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.btn-remove-uploaded {
  position: absolute;
  inset: 0;
  border: none;
  background: rgba(15, 23, 42, 0.55);
  color: #fff;
  font-size: 18px;
  font-weight: 600;
  opacity: 0;
  cursor: pointer;
  transition: opacity 0.2s;
}
.uploaded-image-item:hover .btn-remove-uploaded { opacity: 1; }
.modal-actions { display: flex; justify-content: flex-end; gap: 10px; }
.btn-cancel { background: #f1f5f9; color: #64748b; border: none; padding: 8px 16px; border-radius: 4px; cursor: pointer; font-weight: 600;}
.btn-submit { background: #056de8; color: white; border: none; padding: 8px 16px; border-radius: 4px; cursor: pointer; font-weight: 600;}
.btn-submit:disabled { opacity: 0.5; cursor: not-allowed; }

.pagination-wrap {
  margin-top: 20px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.page-btn {
  border: 1px solid #dbe3ef;
  border-radius: 6px;
  padding: 6px 10px;
  background: #fff;
  color: #334155;
  cursor: pointer;
}

.page-btn.active {
  border-color: #3b82f6;
  color: #1d4ed8;
  background: #eff6ff;
}

.page-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.page-jump {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-left: 6px;
}

.page-jump input {
  width: 64px;
  border: 1px solid #dbe3ef;
  border-radius: 6px;
  padding: 5px 8px;
}

.filter-overlay {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 120;
}

.filter-panel {
  width: min(520px, 92vw);
  background: #fff;
  border-radius: 10px;
  padding: 18px;
}

.filter-title {
  margin: 0 0 14px;
  font-size: 1rem;
  color: #0f172a;
}

.filter-group {
  margin-bottom: 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.filter-group label {
  font-size: 0.88rem;
  color: #475569;
}

.date-range-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.date-range-row input {
  border: 1px solid #dbe3ef;
  border-radius: 6px;
  padding: 7px 10px;
}

.role-filter-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.role-filter-btn {
  border: 1px solid #dbe3ef;
  border-radius: 999px;
  background: #fff;
  padding: 6px 12px;
  cursor: pointer;
  color: #475569;
}

.role-filter-btn.active.learner { border-color: #60a5fa; color: #1d4ed8; background: #eff6ff; }
.role-filter-btn.active.developer { border-color: #4ade80; color: #15803d; background: #f0fdf4; }
.role-filter-btn.active.researcher { border-color: #c084fc; color: #7e22ce; background: #faf5ff; }

.filter-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.btn-clear-filter {
  border: 1px solid #cbd5e1;
  background: #fff;
  color: #475569;
  border-radius: 6px;
  padding: 8px 12px;
  cursor: pointer;
}
</style>