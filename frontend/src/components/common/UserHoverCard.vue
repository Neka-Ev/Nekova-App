<template>
  <div class="hover-card" @click.stop>
    <div class="cover" :style="coverStyle"></div>
    <div class="content">
      <img :src="avatarSrc" alt="avatar" class="avatar-square" />
      <div class="meta">
        <div class="nickname">{{ profile.nickname || fallbackNickname || '匿名用户' }}</div>
        <div class="email" v-if="profile.email">{{ profile.email }}</div>
        <div class="bio">{{ profile.bio || '这个人很神秘，还没有留下个人介绍。' }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { resolveMediaUrl } from '../../services/mediaUrlService'

const props = defineProps({
  userId: {
    type: [Number, String],
    required: true,
  },
  visible: {
    type: Boolean,
    default: false,
  },
  fallbackNickname: {
    type: String,
    default: '',
  },
  fallbackAvatarUrl: {
    type: String,
    default: '',
  },
})

const DEFAULT_AVATAR = '/default-images/avatars/avatar-1.svg'
const DEFAULT_COVER = '/default-images/covers/cover-1.svg'

const profile = ref({
  nickname: '',
  email: '',
  avatarUrl: '',
  coverUrl: '',
  bio: '',
})

const profileCache = new Map()


const loadProfile = async () => {
  const numericUserId = Number(props.userId)
  if (!Number.isFinite(numericUserId) || numericUserId <= 0) {
    return
  }

  if (profileCache.has(numericUserId)) {
    profile.value = profileCache.get(numericUserId)
    return
  }

  try {
    const res = await fetch(`/api/users/${numericUserId}/profile`)
    if (!res.ok) return
    const data = await res.json()
    const normalized = {
      nickname: data?.nickname || '',
      email: data?.email || '',
      avatarUrl: data?.avatarUrl || '',
      coverUrl: data?.coverUrl || '',
      bio: data?.bio || '',
    }
    profileCache.set(numericUserId, normalized)
    profile.value = normalized
  } catch {
    // Keep fallback UI.
  }
}

watch(
  () => [props.visible, props.userId],
  ([visible]) => {
    if (!visible) return
    loadProfile()
  },
  { immediate: true }
)

const avatarSrc = computed(() => {
  return resolveMediaUrl(profile.value.avatarUrl || props.fallbackAvatarUrl || DEFAULT_AVATAR)
})

const coverStyle = computed(() => {
  const cover = resolveMediaUrl(profile.value.coverUrl || DEFAULT_COVER)
  return cover ? { backgroundImage: `url(${cover})` } : {}
})
</script>

<style scoped>
.hover-card {
  width: 280px;
  border: 1px solid #dce8fb;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 10px 28px rgba(26, 54, 93, 0.2);
  overflow: hidden;
}

.cover {
  height: 78px;
  background-size: cover;
  background-position: center;
  background-color: #eef3fb;
}

.content {
  display: flex;
  gap: 12px;
  padding: 12px;
}

.avatar-square {
  width: 52px;
  height: 52px;
  border-radius: 8px;
  object-fit: cover;
  background: #f3f6fb;
  flex-shrink: 0;
}

.meta {
  min-width: 0;
}

.nickname {
  font-weight: 700;
  color: #18325a;
  font-size: 13px;
}

.email {
  margin-top: 2px;
  color: #4b6384;
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.bio {
  margin-top: 6px;
  color: #5f7592;
  font-size: 12px;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
</style>
