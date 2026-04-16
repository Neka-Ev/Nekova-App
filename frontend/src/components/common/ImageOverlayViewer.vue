<template>
  <div
    v-if="visible && normalizedImages.length > 0"
    class="viewer-overlay"
    @click="onBackdropClick"
  >
    <button class="viewer-close" type="button" @click="emitClose" aria-label="close">x</button>

    <button
      v-if="normalizedImages.length > 1"
      class="viewer-nav viewer-nav-prev"
      type="button"
      @click.stop="goPrev"
      aria-label="prev"
    >
      <
    </button>

    <div class="viewer-stage">
      <img
        :src="normalizedImages[currentIndex]"
        alt="preview"
        class="viewer-image"
        :style="imageStyle"
        draggable="false"
        @wheel.prevent="onWheel"
        @pointerdown="onPointerDown"
      >
    </div>

    <button
      v-if="normalizedImages.length > 1"
      class="viewer-nav viewer-nav-next"
      type="button"
      @click.stop="goNext"
      aria-label="next"
    >
      >
    </button>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, watch, ref } from 'vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  images: { type: Array, default: () => [] },
  initialIndex: { type: Number, default: 0 }
})

const emit = defineEmits(['close'])

const currentIndex = ref(0)
const scale = ref(1)
const offsetX = ref(0)
const offsetY = ref(0)
const dragging = ref(false)
const dragStartX = ref(0)
const dragStartY = ref(0)
const dragOriginX = ref(0)
const dragOriginY = ref(0)

const normalizedImages = computed(() =>
  (Array.isArray(props.images) ? props.images : []).filter(Boolean)
)

const imageStyle = computed(() => ({
  transform: `translate(${offsetX.value}px, ${offsetY.value}px) scale(${scale.value})`
}))

const clamp = (value, min, max) => Math.max(min, Math.min(max, value))

const resetTransform = () => {
  scale.value = 1
  offsetX.value = 0
  offsetY.value = 0
}

const emitClose = () => {
  emit('close')
}

const openAt = (index) => {
  if (normalizedImages.value.length === 0) return
  currentIndex.value = clamp(index, 0, normalizedImages.value.length - 1)
  resetTransform()
}

const goPrev = () => {
  if (normalizedImages.value.length <= 1) return
  const next = currentIndex.value - 1
  currentIndex.value = next < 0 ? normalizedImages.value.length - 1 : next
  resetTransform()
}

const goNext = () => {
  if (normalizedImages.value.length <= 1) return
  const next = currentIndex.value + 1
  currentIndex.value = next >= normalizedImages.value.length ? 0 : next
  resetTransform()
}

const onBackdropClick = (event) => {
  if (event.target === event.currentTarget) {
    emitClose()
  }
}

const onWheel = (event) => {
  const step = event.deltaY < 0 ? 0.2 : -0.2
  scale.value = clamp(Number((scale.value + step).toFixed(2)), 1, 5)
  if (scale.value === 1) {
    offsetX.value = 0
    offsetY.value = 0
  }
}

const onPointerMove = (event) => {
  if (!dragging.value || scale.value <= 1) return
  offsetX.value = dragOriginX.value + (event.clientX - dragStartX.value)
  offsetY.value = dragOriginY.value + (event.clientY - dragStartY.value)
}

const onPointerUp = () => {
  dragging.value = false
}

const onPointerDown = (event) => {
  if (scale.value <= 1) return
  dragging.value = true
  dragStartX.value = event.clientX
  dragStartY.value = event.clientY
  dragOriginX.value = offsetX.value
  dragOriginY.value = offsetY.value
}

const onKeydown = (event) => {
  if (!props.visible) return
  if (event.key === 'Escape') {
    emitClose()
  } else if (event.key === 'ArrowLeft') {
    goPrev()
  } else if (event.key === 'ArrowRight') {
    goNext()
  }
}

watch(
  () => props.visible,
  (visible) => {
    document.body.style.overflow = visible ? 'hidden' : ''
    if (visible) {
      openAt(props.initialIndex)
    } else {
      resetTransform()
    }
  }
)

watch(
  () => props.initialIndex,
  (index) => {
    if (props.visible) openAt(index)
  }
)

watch(normalizedImages, () => {
  if (props.visible) openAt(props.initialIndex)
})

window.addEventListener('pointermove', onPointerMove)
window.addEventListener('pointerup', onPointerUp)
window.addEventListener('keydown', onKeydown)

onBeforeUnmount(() => {
  document.body.style.overflow = ''
  window.removeEventListener('pointermove', onPointerMove)
  window.removeEventListener('pointerup', onPointerUp)
  window.removeEventListener('keydown', onKeydown)
})
</script>

<style scoped>
.viewer-overlay {
  position: fixed;
  inset: 0;
  z-index: 1100;
  background: rgba(51, 65, 85, 0.72);
  display: flex;
  align-items: center;
  justify-content: center;
}

.viewer-stage {
  width: 100vw;
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.viewer-image {
  max-width: 88vw;
  max-height: 88vh;
  object-fit: contain;
  user-select: none;
  cursor: grab;
  touch-action: none;
}

.viewer-close,
.viewer-nav {
  position: absolute;
  border: none;
  background: rgba(15, 23, 42, 0.5);
  color: #fff;
  cursor: pointer;
}

.viewer-close {
  top: 18px;
  right: 22px;
  width: 34px;
  height: 34px;
  border-radius: 999px;
  font-size: 20px;
  line-height: 1;
}

.viewer-nav {
  top: 50%;
  transform: translateY(-50%);
  width: 38px;
  height: 64px;
  border-radius: 10px;
  font-size: 24px;
}

.viewer-nav-prev {
  left: 16px;
}

.viewer-nav-next {
  right: 16px;
}
</style>

