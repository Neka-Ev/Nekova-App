const RAW_RESEARCHER_API_ORIGIN = String(import.meta.env.VITE_RESEARCHER_API_ORIGIN || '').trim()

const normalizeOrigin = () => {
  if (!RAW_RESEARCHER_API_ORIGIN) return ''
  if (/^https?:\/\//i.test(RAW_RESEARCHER_API_ORIGIN)) {
    try {
      return new URL(RAW_RESEARCHER_API_ORIGIN).origin
    } catch {
      return RAW_RESEARCHER_API_ORIGIN.replace(/\/$/, '')
    }
  }
  return ''
}

const RESEARCHER_API_ORIGIN = normalizeOrigin()
const RESEARCHER_API_BASE_PATH = '/api/researcher'

export const resolveResearcherApiUrl = (path = '') => {
  const normalizedPath = String(path).trim().replace(/^\/+/, '')
  const suffix = normalizedPath ? `/${normalizedPath}` : ''
  return RESEARCHER_API_ORIGIN
    ? `${RESEARCHER_API_ORIGIN}${RESEARCHER_API_BASE_PATH}${suffix}`
    : `${RESEARCHER_API_BASE_PATH}${suffix}`
}

