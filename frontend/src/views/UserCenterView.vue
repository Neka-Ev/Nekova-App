<template>
  <div class="zhihu-layout">
    <div class="profile-container" v-if="userInfo.id">
      
      <div class="ProfileHeader-card">
        <button class="back-btn" @click="goBackToForum" title="返回社区">
          <svg viewBox="0 0 24 24" width="20" height="20" stroke="currentColor" stroke-width="2" fill="none"><line x1="19" y1="12" x2="5" y2="12"></line><polyline points="12 19 5 12 12 5"></polyline></svg>
          <span>返回社区</span>
        </button>

        <div class="ProfileHeader-cover" :style="coverStyle">
          <button v-if="isSelfProfile" class="btn-edit-cover" @click="triggerCoverUpload">编辑封面图</button>
          <span class="ip-badge">IP属地：{{ ipLocationLabel }}</span>
        </div>
        <div class="ProfileHeader-wrapper">
          <div class="ProfileHeader-main">
            <div class="ProfileHeader-avatar">
              <img :src="resolvedAvatarUrl" alt="avatar" class="avatar-image" />
            </div>
            <div class="ProfileHeader-content">
              <div class="ProfileHeader-title"><h1 class="ProfileHeader-name">{{ userInfo.nickname }}</h1></div>
              <div class="ProfileHeader-info">
                <svg viewBox="0 0 24 24" width="16" height="16" stroke="currentColor" stroke-width="2" fill="none"><path d="M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z"></path><polyline points="22,6 12,13 2,6"></polyline></svg>
                <span>{{ userInfo.email }}</span>
                <button v-if="isSelfProfile" class="link-reset-pwd" @click="goResetPassword">更改密码</button>
              </div>
              <div class="ProfileHeader-meta-row basic-row">
                <span><strong>教育经历</strong> {{ userInfo.education || '未填写' }}</span>
              </div>
            </div>
          </div>
          <button v-if="isSelfProfile" class="btn-edit-profile" @click="openEditProfile">编辑个人资料</button>
          <button
            v-else-if="currentUserId"
            class="btn-edit-profile"
            :class="{ 'is-followed': profileFollowState.isFollowing }"
            @click="toggleProfileFollow"
          >
            {{ profileFollowLabel }}
          </button>
        </div>
        <transition name="detail-slide">
          <div v-if="isDetailExpanded" class="ProfileHeader-expand-panel">
            <div class="ProfileHeader-meta-col">
              <span><strong>居住地</strong> {{ userInfo.location || '未填写' }}</span>
              <span><strong>所在行业</strong> {{ userInfo.industry || '未填写' }}</span>
            </div>
            <div class="profile-detail-inline">
              <div class="profile-detail-header">详细资料</div>
              <div class="profile-detail-content">{{ userInfo.bio || '这个人很神秘，还没有留下个人介绍。' }}</div>
            </div>
          </div>
        </transition>
        <div class="ProfileHeader-bottom-toggle">
          <button class="detail-toggle-btn" @click="toggleDetailExpanded">
            <span class="arrow" :class="{ expanded: isDetailExpanded }">⌄</span>
            <span>{{ isDetailExpanded ? '收起详细资料' : '展开详细资料' }}</span>
          </button>
        </div>
      </div>

      <input ref="avatarInputRef" type="file" accept="image/*" class="hidden-input" @change="onAvatarFileChange" />
      <input ref="coverInputRef" type="file" accept="image/*" class="hidden-input" @change="onCoverFileChange" />

      <div class="Profile-main-layout">
        <main class="Profile-mainColumn">
          <div class="Profile-card">
            <div class="Profile-tabs">
              <button class="Profile-tab-item" :class="{ 'is-active': activeTab === 'published' }" @click="activeTab = 'published'">{{ isSelfProfile ? '我的发布' : 'TA的发布' }}</button>
              <button v-if="isSelfProfile" class="Profile-tab-item" :class="{ 'is-active': activeTab === 'liked' }" @click="activeTab = 'liked'">我的赞同</button>
              <button v-if="isSelfProfile" class="Profile-tab-item" :class="{ 'is-active': activeTab === 'collected' }" @click="activeTab = 'collected'">我的收藏</button>
            </div>
            <div class="Profile-list-content">
              <div v-if="currentList.length === 0" class="empty-state">暂无内容</div>
              <div v-for="post in currentList" :key="post.id" class="ContentItem" @click="goToDetail(post.id)">
                <h2 class="ContentItem-title">{{ post.title }}</h2>
                <div class="ContentItem-snippet">{{ post.snippet }}</div>
                <div class="ContentItem-actions">
                  <span>{{ post.likeCount }} 赞同</span> · <span>{{ post.commentCount }} 评论</span>
                </div>
              </div>
            </div>
          </div>
        </main>

        <aside class="Profile-sideColumn">
          <div class="Profile-card follow-board">
            <div class="follow-item" @click="fetchFollowData('following')">
              <div class="follow-label">关注了</div>
              <div class="follow-value" :class="{'text-blue': sideTab === 'following'}">{{ userInfo.followingCount }}</div>
            </div>
            <div class="follow-divider"></div>
            <div class="follow-item" @click="fetchFollowData('followers')">
              <div class="follow-label">关注者</div>
              <div class="follow-value" :class="{'text-blue': sideTab === 'followers'}">{{ userInfo.followerCount }}</div>
            </div>
          </div>

          <div class="Profile-card side-list-card" v-if="sideTab !== 'none'">
            <div class="side-list-header">
              {{ sideTab === 'following' ? followListFollowingTitle : followListFollowersTitle }}
            </div>
            <div class="side-user-list">
              <div v-if="sideUserList.length === 0" class="side-empty">空空如也~</div>
              <div v-for="u in sideUserList" :key="u.userId" class="side-user-item">
                <div
                  class="s-avatar"
                  :title="`查看 ${u.nickname || '该用户'} 的主页`"
                  @click.stop="goToUserProfile(u.userId)"
                >
                  <img
                    :src="resolvePublicMediaUrl(u.avatarUrl || DEFAULT_AVATAR_URL)"
                    :alt="u.nickname || 'avatar'"
                    class="s-avatar-image"
                  />
                </div>
                <div class="s-info">
                  <span class="s-name">{{ u.nickname }}</span>
                  <span class="s-role" v-if="u.isMutual">互相关注</span>
                </div>
                <div class="s-actions">
                  <button v-if="u.isMutual && currentUserId && u.userId !== currentUserId" class="btn-msg" @click="openChat(u)">私信</button>
                  <button
                    v-else-if="sideTab === 'followers' && !u.isMutual" 
                    class="btn-follow-sm" 
                    @click="toggleFollowUser(u)"
                  >+ 关注</button>
                  <button 
                    v-else-if="sideTab === 'following' && !u.isMutual" 
                    class="btn-followed-sm" 
                    @click="toggleFollowUser(u)"
                  >已关注</button>
                </div>
              </div>
            </div>
          </div>
          
          <div class="side-footer">Nekova AI 炼丹社区</div>
        </aside>
      </div>
    </div>

    <!-- ================= 遮罩层 ================= -->
    <transition name="overlay-fade">
      <div v-if="showChatModal" class="chat-overlay" @click.self="showChatModal = false"></div>
    </transition>

    <!-- ================= 知乎风格私信弹窗（居中） ================= -->
    <transition name="chat-scale">
      <div v-if="showChatModal" class="chat-modal">
        <!-- 顶部栏 -->
        <div class="chat-modal-header">
          <div class="chat-header-info">
            <div class="chat-header-avatar">
              {{ chatTarget?.nickname?.charAt(0).toUpperCase() }}
            </div>
            <div class="chat-header-meta">
              <span class="chat-header-name">{{ chatTarget?.nickname }}</span>
              <span class="chat-header-status">互相关注</span>
            </div>
          </div>
          <button class="btn-close-chat" @click="showChatModal = false">
            <svg viewBox="0 0 24 24" width="18" height="18" stroke="currentColor" stroke-width="2" fill="none">
              <line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line>
            </svg>
          </button>
        </div>

        <!-- 消息体 -->
        <div class="chat-body" ref="chatBodyRef">
          <div v-if="chatHistory.length === 0" class="chat-empty">
            <div class="chat-empty-icon">💬</div>
            <div>暂无聊天记录，打个招呼吧~</div>
          </div>

          <!-- 按时间分组展示消息 -->
          <template v-for="(msg, index) in chatHistory" :key="index">
            <!-- 时间戳（每隔一段时间显示一次） -->
            <div v-if="shouldShowTime(index)" class="chat-timestamp">
              {{ formatTime(msg.createdAt) }}
            </div>
            <div 
              class="chat-bubble-wrapper"
              :class="{ 'is-me': msg.senderId === currentUserId }"
            >
              <!-- 对方头像 -->
              <div class="bubble-avatar" v-if="msg.senderId !== currentUserId">
                {{ chatTarget?.nickname?.charAt(0).toUpperCase() }}
              </div>
              <div class="chat-bubble">{{ msg.content }}</div>

            </div>
          </template>
        </div>

        <!-- Emoji 选择面板 -->
        <transition name="emoji-fade">
          <div v-if="showEmojiPanel" class="emoji-panel">
            <div class="emoji-panel-header">
              <span 
                v-for="cat in emojiCategories" :key="cat.name"
                class="emoji-cat-tab"
                :class="{ active: activeCat === cat.name }"
                @click="activeCat = cat.name"
              >{{ cat.icon }}</span>
            </div>
            <div class="emoji-grid">
              <span 
                v-for="emoji in currentCatEmojis" 
                :key="emoji"
                class="emoji-item"
                @click="insertEmoji(emoji)"
              >{{ emoji }}</span>
            </div>
          </div>
        </transition>

        <!-- 底部工具栏 + 输入框 -->
        <div class="chat-footer">
          <div class="chat-toolbar">
            <button 
              class="toolbar-btn"
              :class="{ active: showEmojiPanel }"
              @click="toggleEmojiPanel"
              title="表情"
            >
              <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.8">
                <circle cx="12" cy="12" r="10"></circle>
                <path d="M8 13s1.5 2 4 2 4-2 4-2"></path>
                <line x1="9" y1="9" x2="9.01" y2="9"></line>
                <line x1="15" y1="9" x2="15.01" y2="9"></line>
              </svg>
            </button>
          </div>
          <div class="chat-input-area">
            <textarea
              ref="inputRef"
              v-model="msgInput"
              placeholder="发消息，按 Enter 发送..."
              class="chat-input"
              rows="1"
              @keydown.enter.exact.prevent="sendMsg"
              @keydown.enter.shift.exact="() => {}"
              @input="autoResize"
            ></textarea>
            <button 
              class="btn-send-msg" 
              :disabled="!msgInput.trim()" 
              @click="sendMsg"
            >发送</button>
          </div>
          <div class="chat-hint">按 Enter 发送，Shift+Enter 换行</div>
        </div>
      </div>
    </transition>

    <transition name="overlay-fade">
      <div v-if="showProfileModal" class="chat-overlay" @click.self="closeEditProfile"></div>
    </transition>

    <transition name="chat-scale">
      <div v-if="showProfileModal" class="profile-modal">
        <div class="profile-modal-header">
          <h3>编辑个人资料</h3>
          <button class="btn-close-chat" @click="closeEditProfile">✕</button>
        </div>
        <div class="profile-modal-body">
          <label class="avatar-upload-row">
            <span>头像</span>
            <button type="button" class="avatar-picker" @click="triggerAvatarUpload">
              <img :src="modalAvatarPreview" alt="当前头像" class="avatar-picker-image" />
              <span>点击更换头像</span>
            </button>
          </label>
          <label>昵称<input v-model="profileDraft.nickname" maxlength="30" /></label>
          <label>个人介绍<textarea v-model="profileDraft.bio" rows="3" maxlength="1000"></textarea></label>
          <label>
            居住地
            <span class="location-select-row">
              <select v-model="locationDraft.country" @change="onCountryChange">
                <option v-for="country in countryOptions" :key="country" :value="country">{{ country }}</option>
              </select>
              <select v-model="locationDraft.region">
                <option value="">请选择地区</option>
                <option v-for="region in regionOptions" :key="region" :value="region">{{ region }}</option>
              </select>
            </span>
          </label>
          <label>所在行业<input v-model="profileDraft.industry" maxlength="64" /></label>
          <label>
            教育经历
            <input v-model="profileDraft.education" list="education-options" maxlength="128" />
            <datalist id="education-options">
              <option v-for="school in filteredEducationOptions" :key="school" :value="school" />
            </datalist>
          </label>
        </div>
        <div class="profile-modal-footer">
          <button class="btn-secondary" @click="closeEditProfile">取消</button>
          <button class="btn-primary" :disabled="savingProfile" @click="saveProfile">{{ savingProfile ? '保存中...' : '保存修改' }}</button>
        </div>
      </div>
    </transition>

    <transition name="overlay-fade">
      <div v-if="showCropModal" class="chat-overlay" @click.self="cancelCrop"></div>
    </transition>

    <transition name="chat-scale">
      <div v-if="showCropModal" class="crop-modal">
        <div class="profile-modal-header">
          <h3>{{ cropTargetType === 'cover' ? '裁剪封面图' : '裁剪头像' }}</h3>
          <button class="btn-close-chat" @click="cancelCrop">✕</button>
        </div>
        <div class="crop-modal-body" :class="{ 'is-cover': cropTargetType === 'cover' }">
          <div class="crop-stage">
            <img ref="cropImageRef" :src="cropSource" alt="crop-source" class="crop-source-image" />
          </div>
          <aside v-if="cropTargetType === 'avatar'" class="crop-preview-panel">
            <div class="crop-preview-title">实时预览</div>
            <div class="crop-preview-card">
              <span class="crop-preview-label">导航栏 32×32</span>
              <img :src="cropPreviewUrls.nav" class="crop-preview-image nav-preview" alt="nav-preview" />
            </div>
            <div class="crop-preview-card">
              <span class="crop-preview-label">讨论区 56×56</span>
              <img :src="cropPreviewUrls.list" class="crop-preview-image list-preview" alt="list-preview" />
            </div>
            <div class="crop-preview-card">
              <span class="crop-preview-label">个人中心 160×160</span>
              <img :src="cropPreviewUrls.profile" class="crop-preview-image profile-preview" alt="profile-preview" />
            </div>
          </aside>
        </div>
        <div class="profile-modal-footer">
          <button class="btn-secondary" @click="cancelCrop">取消</button>
          <button class="btn-primary" :disabled="cropUploading" @click="confirmCropAndUpload">{{ cropUploading ? '上传中...' : '确认并上传' }}</button>
        </div>
      </div>
    </transition>

  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, onUnmounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import axios from 'axios'
import Cropper from 'cropperjs'
import 'cropperjs/dist/cropper.css'
import { uploadUserMedia } from '../services/userMediaService'
import { resolveIpLocationLabel } from '../services/ipGeoService'
import { toggleFollow as toggleFollowApi } from '../services/followService'
import { COUNTRY_REGION_OPTIONS, EDUCATION_SCHOOL_OPTIONS } from '../constants/profileOptions'
import { resolveMediaUrl } from '../services/mediaUrlService'

const API_BASE = '/api'
const WS_ORIGIN = (import.meta.env.VITE_WS_ORIGIN || '').replace(/\/$/, '') || (typeof window !== 'undefined'
  ? `${window.location.protocol === 'https:' ? 'wss' : 'ws'}://${window.location.host}`
  : 'ws://localhost:8080')
const router = useRouter()
const route = useRoute()

const currentUserStr = localStorage.getItem('user')
const currentUserId = currentUserStr ? JSON.parse(currentUserStr).id : null
const profileUserId = computed(() => {
  const routeId = Number(route.params.id)
  if (Number.isFinite(routeId) && routeId > 0) return routeId
  return Number(currentUserId) || null
})
const isSelfProfile = computed(() => Number(currentUserId) > 0 && Number(currentUserId) === Number(profileUserId.value))

const activeTab = ref('published')
const userInfo = ref({})
const publishedPosts = ref([])
const likedPosts = ref([])
const collectedPosts = ref([])

const sideTab = ref('none')
const sideUserList = ref([])
const isDetailExpanded = ref(false)
const profileFollowState = ref({ isFollowing: false, isFollowedBy: false })

const showProfileModal = ref(false)
const savingProfile = ref(false)
const avatarInputRef = ref(null)
const coverInputRef = ref(null)
const showCropModal = ref(false)
const cropTargetType = ref('avatar')
const cropSource = ref('')
const cropUploading = ref(false)
const cropImageRef = ref(null)
const cropPreviewUrls = ref({ nav: '', list: '', profile: '' })
const ipLocationLabel = computed(() => userInfo.value.ipLocation || '未知')
const profileDraft = ref({
  nickname: '',
  avatarUrl: '',
  coverUrl: '',
  bio: '',
  location: '',
  industry: '',
  education: '',
})
const locationDraft = ref({ country: '中国', region: '' })
const originalProfileSnapshot = ref(null)

const showChatModal = ref(false)
const chatTarget = ref(null)
const chatHistory = ref([])
const msgInput = ref('')
const chatBodyRef = ref(null)
const inputRef = ref(null)

// Emoji 面板状态
const showEmojiPanel = ref(false)
const activeCat = ref('常用')

const emojiCategories = [
  {
    name: '常用',
    icon: '⭐',
    emojis: ['😊','😂','🥹','❤️','👍','🙏','😭','🤣','😍','🥰','😘','😅','😆','🎉','✨','💕','🔥','😁','🤔','😎','🤩','😏','😒','😢','😡','🫡','💯','👀','🫶','💪']
  },
  {
    name: '表情',
    icon: '😀',
    emojis: ['😀','😃','😄','😁','😆','😅','🤣','😂','🙂','🙃','😉','😊','😇','🥰','😍','🤩','😘','😗','😚','😙','🥲','😋','😛','😜','🤪','😝','🤑','🤗','🤭','🫢','🫣','🤫','🤔','🫠','🤐','🥴','😐','😑','😶','🫥','😏','😒','🙄','😬','🤥','😌','😔','😪','🤤','😴','😷','🤒','🤕','🤢','🤮','🤧','🥵','🥶','🥴','😵','🤯','🤠','🥳','🥸','😎','🤓','🧐']
  },
  {
    name: '手势',
    icon: '👋',
    emojis: ['👋','🤚','🖐️','✋','🖖','🫱','🫲','🫳','🫴','👌','🤌','🤏','✌️','🤞','🫰','🤟','🤘','🤙','👈','👉','👆','🖕','👇','☝️','🫵','👍','👎','✊','👊','🤛','🤜','👏','🙌','🫶','👐','🤲','🤝','🙏','✍️','💅','🤳','💪','🦾']
  },
  {
    name: '物品',
    icon: '🎁',
    emojis: ['❤️','🧡','💛','💚','💙','💜','🖤','🤍','🤎','💔','❤️‍🔥','❤️‍🩹','💕','💞','💓','💗','💖','💘','💝','🎁','🎊','🎉','🎈','🌹','💐','🌻','🍀','⭐','🌟','💫','✨','🔥','🌈','☀️','🌙','❄️','🌊','🍕','🍔','🍜','🧋','🍰','🎂','☕','🍺','🎮','🎵','🎧','📱','💻','📷']
  }
]

const currentCatEmojis = computed(() => {
  return emojiCategories.find(c => c.name === activeCat.value)?.emojis || []
})

const countryOptions = Object.keys(COUNTRY_REGION_OPTIONS)
const regionOptions = computed(() => COUNTRY_REGION_OPTIONS[locationDraft.value.country] || ['其他'])
const educationKeyword = computed(() => (profileDraft.value.education || '').trim())
const filteredEducationOptions = computed(() => {
  const keyword = educationKeyword.value.toLowerCase()
  if (!keyword) return EDUCATION_SCHOOL_OPTIONS.slice(0, 20)
  return EDUCATION_SCHOOL_OPTIONS
    .filter((name) => name.toLowerCase().includes(keyword))
    .slice(0, 20)
})

const defaultCoverModules = import.meta.glob('../assets/default-images/covers/*.{png,jpg,jpeg,webp,svg}', {
  eager: true,
  import: 'default',
})
const defaultCoverPool = Object.values(defaultCoverModules)
const DEFAULT_AVATAR_URL = '/default-images/avatars/avatar-1.svg'

let ws = null
const WS_URL = `${WS_ORIGIN}/ws/chat`
let cropper = null

const currentList = computed(() => {
  if (activeTab.value === 'published') return publishedPosts.value
  if (activeTab.value === 'liked') return likedPosts.value
  if (activeTab.value === 'collected') return collectedPosts.value
  return []
})

const profileFollowLabel = computed(() => {
  if (profileFollowState.value.isFollowing && profileFollowState.value.isFollowedBy) return '互相关注'
  if (profileFollowState.value.isFollowing) return '已关注'
  return '+ 关注'
})

const followListFollowingTitle = computed(() => (isSelfProfile.value ? '我关注的人' : 'TA关注的人'))
const followListFollowersTitle = computed(() => (isSelfProfile.value ? '关注我的人' : '关注TA的人'))

const pickDeterministicImage = (pool, seed, fallback) => {
  if (!pool.length) return fallback
  const normalized = Number(seed) || 1
  return pool[Math.abs(normalized) % pool.length]
}

const resolvedAvatarUrl = computed(() => {
  return resolvePublicMediaUrl(userInfo.value.avatarUrl || DEFAULT_AVATAR_URL)
})

const resolvedCoverUrl = computed(() => {
  if (userInfo.value.coverUrl) return resolvePublicMediaUrl(userInfo.value.coverUrl)
  return pickDeterministicImage(defaultCoverPool, (userInfo.value.id || 0) + 7, '')
})

const modalAvatarPreview = computed(() => {
  return profileDraft.value.avatarUrl || resolvedAvatarUrl.value
})

const coverStyle = computed(() => {
  if (resolvedCoverUrl.value) {
    return { backgroundImage: `url(${resolvedCoverUrl.value})` }
  }
  return {}
})

const normalizeMediaUrl = (url) => {
  if (url == null) return ''
  // Defensive normalization for values manually edited in DB (spaces/tabs/quotes)
  return String(url).trim().replace(/^['"]+|['"]+$/g, '')
}

const resolvePublicMediaUrl = (url) => {
  return resolveMediaUrl(normalizeMediaUrl(url))
}

const goToDetail = (postId) => router.push(`/forum/post/${postId}`)
const goToUserProfile = (userId) => {
  const id = Number(userId)
  if (!Number.isFinite(id) || id <= 0) return
  router.push(`/user-center/${id}`)
}
const goBackToForum = () => router.push('/forum')
const goResetPassword = () => {
  const email = encodeURIComponent(userInfo.value.email || '')
  router.push(`/reset-password?email=${email}`)
}
const toggleDetailExpanded = () => {
  isDetailExpanded.value = !isDetailExpanded.value
}

const normalizeLocationDraft = () => {
  const raw = (profileDraft.value.location || '').trim()
  if (!raw) {
    locationDraft.value = { country: '中国', region: '' }
    return
  }

  const separators = [' / ', '/', '-', '|']
  let parts = [raw]
  for (const separator of separators) {
    if (raw.includes(separator)) {
      parts = raw.split(separator).map((item) => item.trim()).filter(Boolean)
      break
    }
  }

  if (parts.length >= 2) {
    const [country, region] = parts
    locationDraft.value = {
      country: countryOptions.includes(country) ? country : '其他',
      region,
    }
    return
  }

  const single = parts[0]
  const hitCountry = countryOptions.find((country) => country === single)
  if (hitCountry) {
    locationDraft.value = { country: hitCountry, region: '' }
    return
  }

  const matchedCountry = countryOptions.find((country) => {
    const regions = COUNTRY_REGION_OPTIONS[country] || []
    return regions.some((region) => region === single)
  })

  if (matchedCountry) {
    locationDraft.value = { country: matchedCountry, region: single }
  } else {
    locationDraft.value = { country: '其他', region: single }
  }
}

const composeLocation = () => {
  const country = (locationDraft.value.country || '').trim()
  const region = (locationDraft.value.region || '').trim()
  if (!country && !region) return ''
  if (!region) return country
  return `${country} / ${region}`
}

const onCountryChange = () => {
  if (!regionOptions.value.includes(locationDraft.value.region)) {
    locationDraft.value.region = ''
  }
}

const openEditProfile = () => {
  if (!isSelfProfile.value) return
  originalProfileSnapshot.value = {
    avatarUrl: userInfo.value.avatarUrl || '',
    coverUrl: userInfo.value.coverUrl || '',
  }
  profileDraft.value = {
    nickname: userInfo.value.nickname || '',
    avatarUrl: userInfo.value.avatarUrl || '',
    coverUrl: userInfo.value.coverUrl || '',
    bio: userInfo.value.bio || '',
    location: userInfo.value.location || '',
    industry: userInfo.value.industry || '',
    education: userInfo.value.education || '',
  }
  normalizeLocationDraft()
  showProfileModal.value = true
}

const closeEditProfile = () => {
  if (originalProfileSnapshot.value) {
    userInfo.value.avatarUrl = originalProfileSnapshot.value.avatarUrl
    userInfo.value.coverUrl = originalProfileSnapshot.value.coverUrl
  }
  showProfileModal.value = false
}

const triggerAvatarUpload = () => {
  if (!isSelfProfile.value) return
  if (!showProfileModal.value) {
    openEditProfile()
  }
  nextTick(() => avatarInputRef.value?.click())
}

const triggerCoverUpload = () => {
  if (!isSelfProfile.value) return
  nextTick(() => coverInputRef.value?.click())
}

const saveProfilePartial = async (payload) => {
  if (!isSelfProfile.value || !currentUserId) return null
  try {
    const res = await axios.put(`${API_BASE}/users/${currentUserId}/profile`, payload, {
      headers: {
        'X-User-Id': String(currentUserId),
      },
    })
    userInfo.value = res.data
    syncLocalUser(res.data)
    return res.data
  } catch (error) {
    console.error('资料保存失败', error)
    return null
  }
}

const fileToDataUrl = (file) => new Promise((resolve, reject) => {
  const reader = new FileReader()
  reader.onload = () => resolve(reader.result)
  reader.onerror = reject
  reader.readAsDataURL(file)
})

const initCropper = async () => {
  await nextTick()
  if (!cropImageRef.value) return
  if (cropper) {
    cropper.destroy()
    cropper = null
  }
  cropper = new Cropper(cropImageRef.value, {
    viewMode: 1,
    dragMode: 'move',
    autoCropArea: 0.95,
    responsive: true,
    background: false,
    movable: true,
    zoomable: true,
    scalable: false,
    rotatable: false,
    aspectRatio: cropTargetType.value === 'cover' ? 16 / 5 : 1,
    crop: () => updateCropPreviews(),
  })
  updateCropPreviews()
}

const updateCropPreviews = () => {
  if (!cropper) return

  const previewSizes = cropTargetType.value === 'cover'
    ? {
        nav: { width: 320, height: 100 },
        list: { width: 480, height: 150 },
        profile: { width: 800, height: 250 },
      }
    : {
        nav: { width: 32, height: 32 },
        list: { width: 56, height: 56 },
        profile: { width: 160, height: 160 },
      }

  Object.entries(previewSizes).forEach(([key, size]) => {
    const canvas = cropper.getCroppedCanvas({
      width: size.width,
      height: size.height,
      imageSmoothingEnabled: true,
      imageSmoothingQuality: 'high',
    })
    cropPreviewUrls.value[key] = canvas?.toDataURL('image/jpeg', 0.85) || cropSource.value
  })
}

const openCropModal = async (file, type) => {
  cropTargetType.value = type
  cropSource.value = await fileToDataUrl(file)
  cropPreviewUrls.value = { nav: '', list: '', profile: '' }
  showCropModal.value = true
  await initCropper()
}

const cancelCrop = () => {
  showCropModal.value = false
  cropSource.value = ''
  cropPreviewUrls.value = { nav: '', list: '', profile: '' }
  if (cropper) {
    cropper.destroy()
    cropper = null
  }
}

const cropToBlob = (canvas) => new Promise((resolve) => {
  canvas.toBlob((blob) => resolve(blob), 'image/jpeg', 0.9)
})

const confirmCropAndUpload = async () => {
  if (!cropper || !currentUserId) return
  cropUploading.value = true
  try {
    const canvas = cropper.getCroppedCanvas({
      width: cropTargetType.value === 'cover' ? 1600 : 512,
      height: cropTargetType.value === 'cover' ? 500 : 512,
      imageSmoothingEnabled: true,
      imageSmoothingQuality: 'high',
    })
    const blob = await cropToBlob(canvas)
    if (!blob) throw new Error('裁剪失败')

    const uploadedUrl = await uploadUserMedia(currentUserId, blob, cropTargetType.value)
    if (!uploadedUrl) throw new Error('上传失败')

    if (cropTargetType.value === 'avatar') {
      profileDraft.value.avatarUrl = uploadedUrl
      userInfo.value.avatarUrl = uploadedUrl
    } else {
      profileDraft.value.coverUrl = uploadedUrl
      userInfo.value.coverUrl = uploadedUrl
    }

    await saveProfilePartial(
      cropTargetType.value === 'avatar'
        ? { avatarUrl: uploadedUrl }
        : { coverUrl: uploadedUrl }
    )

    cancelCrop()
  } catch (error) {
    console.error('图片上传失败', error)
    alert('图片上传失败，请稍后重试')
  } finally {
    cropUploading.value = false
  }
}

const onAvatarFileChange = async (event) => {
  const file = event.target.files?.[0]
  if (!file) return
  await openCropModal(file, 'avatar')
  event.target.value = ''
}

const onCoverFileChange = async (event) => {
  const file = event.target.files?.[0]
  if (!file) return
  await openCropModal(file, 'cover')
  event.target.value = ''
}

const syncLocalUser = (profile) => {
  const raw = localStorage.getItem('user')
  if (!raw) return
  try {
    const parsed = JSON.parse(raw)
    parsed.nickname = profile.nickname || parsed.nickname
    parsed.avatarUrl = profile.avatarUrl || parsed.avatarUrl
    parsed.coverUrl = profile.coverUrl || parsed.coverUrl
    parsed.bio = profile.bio || parsed.bio
    parsed.location = profile.location || parsed.location
    parsed.industry = profile.industry || parsed.industry
    parsed.education = profile.education || parsed.education
    localStorage.setItem('user', JSON.stringify(parsed))
    window.dispatchEvent(new Event('user-profile-updated'))
  } catch (e) {
    console.error('同步本地用户信息失败', e)
  }
}

const saveProfile = async () => {
  if (!isSelfProfile.value || !currentUserId) return
  savingProfile.value = true
  try {
    profileDraft.value.location = composeLocation()
    const res = await saveProfilePartial(profileDraft.value)
    if (!res) {
      throw new Error('保存失败')
    }
    originalProfileSnapshot.value = null
    showProfileModal.value = false
  } catch (error) {
    console.error('更新个人资料失败', error)
    alert('保存失败，请稍后重试')
  } finally {
    savingProfile.value = false
  }
}

const runIpGeoProbe = async () => {
  if (typeof window === 'undefined') return
  if (!isSelfProfile.value || !currentUserId) return

  const backendLabel = userInfo.value?.ipLocation || '未知'
  if (backendLabel && backendLabel !== '未知') return

  try {
    const label = await resolveIpLocationLabel()
    if (!label || label === '未知' || label === '本地网络') return

    const res = await axios.put(
      `${API_BASE}/users/${currentUserId}/ip-location`,
      { ipLocation: label },
      { headers: { 'X-User-Id': String(currentUserId) } }
    )
    userInfo.value = res.data
  } catch (error) {
    console.log('[UserCenter][ip-probe] probe failed', error)
  }
}

const syncProfileFollowState = async () => {
  const targetUserId = Number(profileUserId.value)
  if (!currentUserId || !targetUserId || isSelfProfile.value) {
    profileFollowState.value = { isFollowing: false, isFollowedBy: false }
    return
  }

  try {
    const [followingRes, followersRes] = await Promise.all([
      axios.get(`${API_BASE}/users/${currentUserId}/following`),
      axios.get(`${API_BASE}/users/${currentUserId}/followers`),
    ])
    const followingSet = new Set((followingRes.data || []).map((item) => Number(item.userId)))
    const followersSet = new Set((followersRes.data || []).map((item) => Number(item.userId)))
    profileFollowState.value = {
      isFollowing: followingSet.has(targetUserId),
      isFollowedBy: followersSet.has(targetUserId),
    }
  } catch (error) {
    console.error('同步资料卡关注状态失败', error)
  }
}

const toggleProfileFollow = async () => {
  if (!currentUserId) {
    alert('请先登录再操作')
    return
  }

  const targetUserId = Number(profileUserId.value)
  if (!Number.isFinite(targetUserId) || targetUserId <= 0 || targetUserId === Number(currentUserId)) {
    return
  }

  try {
    const isNowFollowing = await toggleFollowApi(currentUserId, targetUserId)
    const wasFollowing = profileFollowState.value.isFollowing
    profileFollowState.value.isFollowing = isNowFollowing

    if (typeof userInfo.value.followerCount === 'number' && wasFollowing !== isNowFollowing) {
      userInfo.value.followerCount += isNowFollowing ? 1 : -1
    }
  } catch (error) {
    console.error('资料卡关注操作失败', error)
    alert('操作失败，请重试')
  }
}

onMounted(async () => {
      await syncProfileFollowState()
  if (!profileUserId.value) {
    alert('用户不存在')
    return
  }

  if (currentUserId) {
    ws = new WebSocket(`${WS_URL}/${currentUserId}`)
    ws.onopen = () => console.log('WebSocket 连接成功！')
    ws.onmessage = (event) => {
      const newMsg = JSON.parse(event.data)
      if (showChatModal.value && chatTarget.value && chatTarget.value.userId === newMsg.senderId) {
        chatHistory.value.push(newMsg)
        scrollToBottom()
      } else {
        console.log('收到新消息，来自用户：', newMsg.senderId)
      }
    }
  }

  const loadUserCenterData = async () => {
    const targetUserId = profileUserId.value
    if (!targetUserId) return

    activeTab.value = 'published'
    sideTab.value = 'none'
    sideUserList.value = []

    try {
      if (isSelfProfile.value) {
        const [profileRes, publishedRes, likedRes, collectedRes] = await Promise.all([
          axios.get(`${API_BASE}/users/${targetUserId}/profile`, {
            headers: { 'X-User-Id': String(currentUserId) },
          }),
          axios.get(`${API_BASE}/users/${targetUserId}/posts`),
          axios.get(`${API_BASE}/users/${targetUserId}/likes`),
          axios.get(`${API_BASE}/users/${targetUserId}/collections`),
        ])
        userInfo.value = profileRes.data
        publishedPosts.value = publishedRes.data
        likedPosts.value = likedRes.data
        collectedPosts.value = collectedRes.data
      } else {
        const [profileRes, publishedRes] = await Promise.all([
          axios.get(`${API_BASE}/users/${targetUserId}/profile`),
          axios.get(`${API_BASE}/users/${targetUserId}/posts`),
        ])
        userInfo.value = profileRes.data
        publishedPosts.value = publishedRes.data
        likedPosts.value = []
        collectedPosts.value = []
      }


      await runIpGeoProbe()
    } catch (error) {
      console.error('加载用户中心数据失败:', error)
    }
  }

  await loadUserCenterData()
  watch(() => route.params.id, loadUserCenterData)
})

onUnmounted(() => {
  if (ws) ws.close()
  if (cropper) {
    cropper.destroy()
    cropper = null
  }
})

const fetchFollowData = async (type) => {
  const targetUserId = profileUserId.value
  if (!targetUserId) return
  sideTab.value = type
  try {
    const endpoint = type === 'following' ? 'following' : 'followers'
    const res = await axios.get(`${API_BASE}/users/${targetUserId}/${endpoint}`)
    sideUserList.value = res.data
  } catch (error) {
    console.error('获取列表失败')
  }
}

const toggleFollowUser = async (targetUser) => {
  if (!currentUserId) {
    alert('请先登录再操作')
    return
  }
  try {
    const isNowFollowing = await toggleFollowApi(currentUserId, targetUser.userId)
    if (sideTab.value === 'followers') {
      targetUser.isMutual = isNowFollowing
      userInfo.value.followingCount += (isNowFollowing ? 1 : -1)
    } else if (sideTab.value === 'following') {
      fetchFollowData('following')
      userInfo.value.followingCount -= 1
    }
  } catch (error) {
    console.error('关注操作失败', error)
    alert('操作失败，请重试')
  }
}

const openChat = async (targetUser) => {
  if (!currentUserId) {
    alert('请先登录再操作')
    return
  }
  if (Number(targetUser?.userId) === Number(currentUserId)) {
    alert('不能给自己发私信')
    return
  }
  chatTarget.value = targetUser
  showChatModal.value = true
  showEmojiPanel.value = false
  await fetchChatHistory()
}

const fetchChatHistory = async () => {
  try {
    const res = await axios.get(`${API_BASE}/messages/history?uid=${currentUserId}&tid=${chatTarget.value.userId}`)
    chatHistory.value = res.data
    scrollToBottom()
  } catch (error) {
    console.error('拉取聊天记录失败', error)
  }
}

const sendMsg = async () => {
  if (!msgInput.value.trim()) return
  const content = msgInput.value
  try {
    await axios.post(`${API_BASE}/messages/send`, {
      senderId: currentUserId,
      receiverId: chatTarget.value.userId,
      content
    })
    chatHistory.value.push({
      senderId: currentUserId,
      content,
      createdAt: new Date().toISOString()
    })
    msgInput.value = ''
    showEmojiPanel.value = false
    await nextTick()
    if (inputRef.value) {
      inputRef.value.style.height = 'auto'
    }
    scrollToBottom()
  } catch (error) {
    alert('发送失败: ' + (error.response?.data || '未知错误'))
  }
}

const scrollToBottom = () => {
  nextTick(() => {
    if (chatBodyRef.value) {
      chatBodyRef.value.scrollTop = chatBodyRef.value.scrollHeight
    }
  })
}

const toggleEmojiPanel = () => {
  showEmojiPanel.value = !showEmojiPanel.value
}

const insertEmoji = (emoji) => {
  msgInput.value += emoji
  inputRef.value?.focus()
}

const autoResize = () => {
  const el = inputRef.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 120) + 'px'
}

// 时间处理
const shouldShowTime = (index) => {
  if (index === 0) return true
  const cur = chatHistory.value[index]
  const prev = chatHistory.value[index - 1]
  if (!cur.createdAt || !prev.createdAt) return false
  return new Date(cur.createdAt) - new Date(prev.createdAt) > 5 * 60 * 1000
}

const formatTime = (iso) => {
  if (!iso) return ''
  const d = new Date(iso)
  const now = new Date()
  const isSameDay = d.toDateString() === now.toDateString()
  if (isSameDay) {
    return d.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  }
  return d.toLocaleString('zh-CN', { month: 'numeric', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}
</script>

<style scoped>
.zhihu-layout { background-color: #f6f6f6; min-height: 100vh; padding-bottom: 60px; color: #121212; font-family: -apple-system, sans-serif; }
.profile-container { max-width: 1000px; margin: 0 auto; padding-top: 92px; }
.ProfileHeader-card { position: relative; background: #fff; border-radius: 2px; box-shadow: 0 1px 3px rgba(18,18,18,.1); margin-bottom: 10px; overflow: hidden; }

.back-btn {
  position: absolute; top: 60px; left: 20px; z-index: 10;
  display: flex; align-items: center; gap: 6px;
  background: transparent; border: none; padding: 8px 12px;
  border-radius: 6px; cursor: pointer; font-size: 0.9rem;
  color: #64748b; transition: all 0.2s ease;
}
.back-btn:hover { background: rgba(5, 109, 232, 0.1); color: #056de8; transform: translateX(-2px); }

.ProfileHeader-cover {
  position: relative;
  height: 200px;
  background: #f6f6f6;
  border-bottom: 1px solid #ebebeb;
  background-size: cover;
  background-position: center;
}
.ProfileHeader-wrapper { position: relative; padding: 0 20px 24px; display: flex; justify-content: space-between; align-items: flex-end; }
.ProfileHeader-main { display: flex; align-items: flex-end; }
.ProfileHeader-avatar { position: absolute; top: -24px; width: 160px; height: 160px; background-color: #fff; border: 4px solid #fff; border-radius: 8px; display: flex; justify-content: center; align-items: center; font-size: 5rem; font-weight: bold; color: #444; box-shadow: 0 0 10px rgba(0,0,0,.05); background-image: linear-gradient(135deg, #e2e8f0 0%, #f8fafc 100%); overflow: hidden; }
.avatar-image { width: 100%; height: 100%; object-fit: cover; }
.ProfileHeader-content { margin-left: 180px; padding-top: 16px; }
.ProfileHeader-name { font-size: 1.6rem; font-weight: 600; margin: 0 0 8px 0; }
.ProfileHeader-info { display: flex; align-items: center; gap: 8px; font-size: 0.95rem; color: #8590a6; }
.link-reset-pwd {
  border: none;
  background: none;
  cursor: pointer;
  color: #94a3b8;
  font-size: 12px;
  padding: 0;
}
.link-reset-pwd:hover { color: #64748b; text-decoration: underline; }
.ProfileHeader-meta-row { display: flex; gap: 16px; margin-top: 10px; color: #57606a; font-size: 14px; }
.ProfileHeader-meta-row.basic-row { margin-top: 14px; }
.ProfileHeader-meta-row strong { margin-right: 6px; color: #111827; }
.btn-edit-profile { border: 1px solid #056de8; background: #fff; color: #056de8; border-radius: 6px; padding: 8px 16px; font-weight: 600; cursor: pointer; }
.btn-edit-profile:hover { background: #eff6ff; }
.btn-edit-profile.is-followed { border-color: #d1d5db; color: #6b7280; }
.btn-edit-profile.is-followed:hover { background: #f3f4f6; }
.btn-edit-cover { position: absolute; right: 16px; top: 14px; border: none; background: rgba(17,24,39,0.68); color: #fff; padding: 6px 10px; border-radius: 14px; cursor: pointer; font-size: 12px; }
.ip-badge { position: absolute; right: 16px; bottom: 14px; background: rgba(255,255,255,0.88); color: #334155; border-radius: 16px; padding: 4px 10px; font-size: 12px; }
.ProfileHeader-expand-panel {
  padding: 4px 20px 0;
  border-top: 1px solid #edf1f7;
}
.detail-toggle-btn {
  border: none;
  background: transparent;
  color: #64748b;
  padding: 0;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  cursor: pointer;
}
.detail-toggle-btn:hover { color: #056de8; }
.arrow { transition: transform 0.2s ease; font-size: 12px; }
.arrow.expanded { transform: rotate(180deg); }
.ProfileHeader-meta-col {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  color: #3f4d63;
  font-size: 14px;
}
.ProfileHeader-meta-col strong { display: inline-block; width: 68px; color: #111827; }
.ProfileHeader-bottom-toggle {
  border-top: 1px solid #edf1f7;
  padding: 10px 20px 12px;
}
.profile-detail-inline { padding: 12px 0 14px; }
.profile-detail-header { font-weight: 700; margin-bottom: 8px; }
.profile-detail-content { color: #475569; line-height: 1.7; }
.hidden-input { display: none; }

.detail-slide-enter-active,
.detail-slide-leave-active {
  transition: all 0.26s ease;
  overflow: hidden;
}

.detail-slide-enter-from,
.detail-slide-leave-to {
  opacity: 0;
  max-height: 0;
  transform: translateY(-8px);
}

.detail-slide-enter-to,
.detail-slide-leave-from {
  opacity: 1;
  max-height: 360px;
  transform: translateY(0);
}
.Profile-main-layout { display: flex; gap: 10px; align-items: flex-start; }
.Profile-mainColumn { flex: 1; min-width: 0; }
.Profile-sideColumn { width: 296px; flex-shrink: 0; }
.Profile-card { background: #fff; border-radius: 2px; box-shadow: 0 1px 3px rgba(18,18,18,.1); margin-bottom: 10px; }
.Profile-tabs { display: flex; border-bottom: 1px solid #f0f2f7; padding: 0 20px; }
.Profile-tab-item { background: none; border: none; padding: 16px 20px; font-size: 1.05rem; color: #121212; cursor: pointer; border-bottom: 3px solid transparent; font-weight: 500; }
.Profile-tab-item.is-active { color: #056de8; border-bottom-color: #056de8; font-weight: 600; }
.empty-state { padding: 60px 0; text-align: center; color: #8590a6; font-size: 1rem; }
.ContentItem { padding: 20px; border-bottom: 1px solid #f0f2f7; cursor: pointer; }
.ContentItem:hover { background-color: #fafafa; }
.ContentItem-title { font-size: 1.15rem; font-weight: 600; margin: 0 0 8px 0; }
.ContentItem-snippet { font-size: 0.95rem; color: #444; margin-bottom: 12px; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.ContentItem-actions { font-size: 0.85rem; color: #8590a6; }
.follow-board { display: flex; padding: 16px 0; }
.follow-item { flex: 1; display: flex; flex-direction: column; align-items: center; cursor: pointer; }
.follow-item:hover .follow-value { color: #056de8; }
.follow-label { font-size: 0.9rem; color: #8590a6; margin-bottom: 4px; }
.follow-value { font-size: 1.2rem; font-weight: 600; color: #121212; }
.text-blue { color: #056de8 !important; }
.follow-divider { width: 1px; background-color: #ebebeb; margin: 10px 0; }
.side-footer { font-size: 0.85rem; color: #8590a6; text-align: center; margin-top: 16px; }
.side-list-card { padding: 16px; }
.side-list-header { font-weight: 600; border-bottom: 1px solid #ebebeb; padding-bottom: 12px; margin-bottom: 12px; }
.side-empty { text-align: center; color: #8590a6; padding: 20px 0; font-size: 0.9rem; }
.side-user-item { display: flex; align-items: center; gap: 12px; padding: 8px 0; }
.s-avatar { width: 36px; height: 36px; background: #f6f6f6; border-radius: 4px; display: flex; justify-content: center; align-items: center; font-weight: bold; flex-shrink: 0; overflow: hidden; cursor: pointer; }
.s-avatar-image { width: 100%; height: 100%; object-fit: cover; }
.s-info { flex: 1; display: flex; flex-direction: column; }
.s-name { font-size: 0.95rem; font-weight: 600; }
.s-role { font-size: 0.75rem; color: #8590a6; background: #f0f2f7; padding: 2px 6px; border-radius: 2px; width: fit-content; margin-top: 4px; }
.s-actions { display: flex; align-items: center; }
.btn-msg { background: #056de8; color: white; border: none; padding: 6px 14px; border-radius: 4px; cursor: pointer; font-size: 0.85rem; font-weight: 600; transition: background 0.2s; }
.btn-msg:hover { background: #045bb2; }
.btn-follow-sm { background: rgba(5,109,232,0.1); color: #056de8; border: none; padding: 6px 14px; border-radius: 4px; cursor: pointer; font-size: 0.85rem; font-weight: 600; transition: background 0.2s; }
.btn-follow-sm:hover { background: rgba(5,109,232,0.15); }
.btn-followed-sm { background: #ebebeb; color: #8590a6; border: none; padding: 6px 14px; border-radius: 4px; cursor: pointer; font-size: 0.85rem; font-weight: 600; transition: background 0.2s; }
.btn-followed-sm:hover { background: #e0e0e0; }

/* ======== 遮罩层 ======== */
.chat-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.45);
  z-index: 999;
  backdrop-filter: blur(2px);
}
.overlay-fade-enter-active, .overlay-fade-leave-active {
  transition: opacity 0.25s ease;
}
.overlay-fade-enter-from, .overlay-fade-leave-to { opacity: 0; }

/* ======== 知乎风格私信弹窗（居中） ======== */
.chat-modal {
  position: fixed;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 520px;
  height: 600px;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 8px 40px rgba(0,0,0,0.18);
  display: flex;
  flex-direction: column;
  z-index: 1000;
  overflow: hidden;
}

/* 弹窗进出动画 */
.chat-scale-enter-active, .chat-scale-leave-active {
  transition: transform 0.25s cubic-bezier(0.34, 1.56, 0.64, 1), opacity 0.2s ease;
}
.chat-scale-enter-from, .chat-scale-leave-to {
  transform: translate(-50%, -50%) scale(0.92);
  opacity: 0;
}

/* 顶部栏 */
.chat-modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-bottom: 1px solid #f0f2f7;
  background: #fff;
  flex-shrink: 0;
}
.chat-header-info { display: flex; align-items: center; gap: 10px; }
.chat-header-avatar {
  width: 36px; height: 36px;
  background: linear-gradient(135deg, #e2e8f0, #f8fafc);
  border-radius: 50%;
  display: flex; justify-content: center; align-items: center;
  font-weight: bold; font-size: 1rem; color: #444;
  flex-shrink: 0;
}
.chat-header-meta { display: flex; flex-direction: column; }
.chat-header-name { font-size: 1rem; font-weight: 600; color: #121212; line-height: 1.3; }
.chat-header-status { font-size: 0.75rem; color: #8590a6; }
.btn-close-chat {
  background: none; border: none; cursor: pointer;
  color: #8590a6; padding: 4px; border-radius: 4px;
  display: flex; align-items: center; justify-content: center;
  transition: color 0.2s, background 0.2s;
}
.btn-close-chat:hover { color: #121212; background: #f0f2f7; }

/* 消息体 */
.chat-body {
  flex: 1;
  padding: 16px 12px;
  overflow-y: auto;
  background: #f9fafb;
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-height: 0;
}
.chat-body::-webkit-scrollbar { width: 4px; }
.chat-body::-webkit-scrollbar-track { background: transparent; }
.chat-body::-webkit-scrollbar-thumb { background: #dde; border-radius: 2px; }

.chat-empty {
  display: flex; flex-direction: column; align-items: center;
  justify-content: center; gap: 8px;
  color: #8590a6; font-size: 0.9rem;
  padding: 40px 0; flex: 1;
}
.chat-empty-icon { font-size: 2rem; }

/* 时间戳 */
.chat-timestamp {
  text-align: center;
  font-size: 0.75rem;
  color: #b0b8c4;
  margin: 8px 0 4px;
  user-select: none;
}

/* 气泡 */
.chat-bubble-wrapper {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  margin: 2px 0;
}
.chat-bubble-wrapper.is-me {
  flex-direction: row-reverse;
}
.bubble-avatar {
  width: 30px; height: 30px;
  background: linear-gradient(135deg, #e2e8f0, #f8fafc);
  border-radius: 50%;
  display: flex; justify-content: center; align-items: center;
  font-weight: bold; font-size: 0.8rem; color: #444;
  flex-shrink: 0;
}
.self-avatar {
  background: linear-gradient(135deg, #c7deff, #e8f3ff);
  color: #056de8;
}
.chat-bubble {
  max-width: 68%;
  padding: 10px 13px;
  border-radius: 16px;
  font-size: 0.93rem;
  line-height: 1.55;
  word-break: break-word;
  background: #fff;
  border: 1px solid #ebebeb;
  color: #121212;
  box-shadow: 0 1px 2px rgba(0,0,0,0.04);
}
.chat-bubble-wrapper.is-me .chat-bubble {
  background: #056de8;
  border-color: #056de8;
  color: #fff;
  border-radius: 16px 16px 4px 16px;
}
.chat-bubble-wrapper:not(.is-me) .chat-bubble {
  border-radius: 16px 16px 16px 4px;
}

/* Emoji 面板 */
.emoji-panel {
  background: #fff;
  border-top: 1px solid #f0f2f7;
  padding: 8px;
  flex-shrink: 0;
}
.emoji-panel-header {
  display: flex; gap: 4px;
  margin-bottom: 6px;
  border-bottom: 1px solid #f0f2f7;
  padding-bottom: 6px;
}
.emoji-cat-tab {
  padding: 4px 8px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 1rem;
  transition: background 0.15s;
}
.emoji-cat-tab:hover { background: #f0f2f7; }
.emoji-cat-tab.active { background: #e8f3ff; }
.emoji-grid {
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 2px;
  max-height: 140px;
  overflow-y: auto;
}
.emoji-grid::-webkit-scrollbar { width: 3px; }
.emoji-grid::-webkit-scrollbar-thumb { background: #dde; border-radius: 2px; }
.emoji-item {
  display: flex; justify-content: center; align-items: center;
  height: 34px;
  font-size: 1.2rem;
  cursor: pointer;
  border-radius: 4px;
  transition: background 0.1s, transform 0.1s;
  user-select: none;
}
.emoji-item:hover { background: #f0f2f7; transform: scale(1.2); }

/* emoji面板动画 */
.emoji-fade-enter-active, .emoji-fade-leave-active {
  transition: opacity 0.15s, transform 0.15s;
}
.emoji-fade-enter-from, .emoji-fade-leave-to {
  opacity: 0;
  transform: translateY(4px);
}

/* 底部输入区 */
.chat-footer {
  border-top: 1px solid #f0f2f7;
  background: #fff;
  flex-shrink: 0;
  padding: 0;
}
.chat-toolbar {
  display: flex;
  align-items: center;
  gap: 2px;
  padding: 6px 10px 4px;
}
.toolbar-btn {
  background: none; border: none; cursor: pointer;
  color: #8590a6; padding: 5px;
  border-radius: 4px;
  display: flex; align-items: center; justify-content: center;
  transition: color 0.15s, background 0.15s;
}
.toolbar-btn:hover, .toolbar-btn.active {
  color: #056de8;
  background: rgba(5,109,232,0.08);
}
.chat-input-area {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  padding: 0 10px 8px;
}
.chat-input {
  flex: 1;
  padding: 8px 12px;
  border: 1px solid #ebebeb;
  border-radius: 6px;
  outline: none;
  background: #f9fafb;
  font-size: 0.93rem;
  line-height: 1.5;
  resize: none;
  min-height: 36px;
  max-height: 120px;
  overflow-y: auto;
  transition: border 0.2s, background 0.2s;
  font-family: inherit;
}
.chat-input:focus { border-color: #056de8; background: #fff; }
.btn-send-msg {
  background: #056de8; color: white;
  border: none; padding: 8px 16px;
  border-radius: 6px; cursor: pointer;
  font-weight: 600; font-size: 0.9rem;
  white-space: nowrap;
  transition: background 0.2s;
  align-self: flex-end;
}
.btn-send-msg:hover:not(:disabled) { background: #045bb2; }
.btn-send-msg:disabled { background: #b0c9f5; cursor: not-allowed; }
.chat-hint {
  text-align: center;
  font-size: 0.72rem;
  color: #c0c8d4;
  padding: 0 0 6px;
  user-select: none;
}

.profile-modal {
  position: fixed;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 560px;
  max-width: calc(100vw - 40px);
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 8px 40px rgba(0,0,0,0.18);
  z-index: 1001;
  overflow: hidden;
}

.crop-modal {
  position: fixed;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 920px;
  max-width: calc(100vw - 40px);
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 8px 40px rgba(0,0,0,0.18);
  z-index: 1001;
  overflow: hidden;
}

.crop-modal-body {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 260px;
  gap: 16px;
  height: min(65vh, 620px);
  background: #f8fafc;
  padding: 14px;
  box-sizing: border-box;
}

.crop-modal-body.is-cover {
  grid-template-columns: 1fr;
}

.crop-stage {
  min-width: 0;
  min-height: 0;
  overflow: hidden;
  background: #111827;
  border-radius: 12px;
}

.crop-source-image {
  width: 100%;
  height: 100%;
  object-fit: contain;
  display: block;
}

.crop-preview-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow-y: auto;
  padding-right: 4px;
}

.crop-preview-title {
  font-weight: 700;
  color: #0f172a;
  font-size: 14px;
}

.crop-preview-card {
  border: 1px solid #dbe7f3;
  border-radius: 10px;
  background: #fff;
  padding: 10px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.crop-preview-label {
  color: #475569;
  font-size: 12px;
}

.crop-preview-image {
  display: block;
  object-fit: cover;
  border-radius: 10px;
  border: 1px solid #e5e7eb;
  background: #eef2f7;
}

.nav-preview {
  width: 32px;
  height: 32px;
  border-radius: 50%;
}

.list-preview {
  width: 56px;
  height: 56px;
}

.profile-preview {
  width: 160px;
  height: 160px;
}

.profile-modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 16px;
  border-bottom: 1px solid #eef2f7;
}

.profile-modal-header h3 { margin: 0; font-size: 18px; }

.profile-modal-body {
  padding: 16px;
  display: grid;
  grid-template-columns: 1fr;
  gap: 10px;
}

.profile-modal-body label {
  display: grid;
  gap: 6px;
  color: #334155;
  font-size: 14px;
}

.avatar-upload-row { margin-bottom: 2px; }

.avatar-picker {
  border: 1px dashed #c9d5e7;
  border-radius: 10px;
  padding: 10px;
  background: #f8fbff;
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
}

.avatar-picker-image {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid #fff;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.12);
}

.profile-modal-body input,
.profile-modal-body textarea {
  border: 1px solid #dbe2ea;
  border-radius: 8px;
  padding: 9px 10px;
  font-size: 14px;
  outline: none;
}

.location-select-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.location-select-row select {
  border: 1px solid #dbe2ea;
  border-radius: 8px;
  padding: 9px 10px;
  font-size: 14px;
  outline: none;
  background: #fff;
}

.location-select-row select:focus {
  border-color: #2563eb;
}

.profile-modal-body input:focus,
.profile-modal-body textarea:focus { border-color: #2563eb; }

.profile-modal-footer {
  padding: 12px 16px 16px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.btn-secondary,
.btn-primary {
  border-radius: 8px;
  padding: 8px 14px;
  cursor: pointer;
  border: 1px solid transparent;
}

.btn-secondary { background: #eef2f7; color: #334155; }
.btn-primary { background: #2563eb; color: #fff; }
.btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }
</style>