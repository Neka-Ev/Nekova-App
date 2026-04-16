import axios from 'axios'

const API_BASE = '/api'

export const uploadUserMedia = async (userId, fileBlob, type) => {
  const formData = new FormData()
  const fallbackName = `${type}.jpg`
  const fileName = fileBlob?.name || fallbackName
  formData.append('file', fileBlob, fileName)
  formData.append('type', type)

  const response = await axios.post(`${API_BASE}/users/${userId}/media`, formData)

  return response?.data?.url || ''
}

