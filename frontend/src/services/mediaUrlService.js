const MEDIA_ORIGIN_RAW = String(import.meta.env.VITE_MEDIA_ORIGIN || '').trim()

const normalizeMediaOrigin = () => {
  if (!MEDIA_ORIGIN_RAW) return ''
  if (/^https?:\/\//i.test(MEDIA_ORIGIN_RAW)) {
    try {
      // Keep only scheme+host to avoid '/uploads' suffix breaking '/default-images' URLs.
      return new URL(MEDIA_ORIGIN_RAW).origin
    } catch {
      return MEDIA_ORIGIN_RAW.replace(/\/$/, '')
    }
  }
  // Relative values are ignored to keep '/default-images' and '/uploads' at app-root paths.
  return ''
}

const MEDIA_ORIGIN = normalizeMediaOrigin()

export const resolveMediaUrl = (url) => {
  if (url == null) return ''
  const normalized = String(url).trim().replace(/^['"]+|['"]+$/g, '')
  if (!normalized) return ''
  if (/^https?:\/\//i.test(normalized) || normalized.startsWith('data:')) return normalized
  const normalizedPath = `${normalized.startsWith('/') ? '' : '/'}${normalized}`
  return MEDIA_ORIGIN ? `${MEDIA_ORIGIN}${normalizedPath}` : normalizedPath
}

