import axios from 'axios'
import router from '@/router'

export const apiClient = axios.create({
  baseURL: '/api',
  headers: {
    'Content-Type': 'application/json',
  },
})

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  // Laisser le navigateur poser le boundary multipart (upload CV / lettre).
  if (config.data instanceof FormData) {
    delete config.headers['Content-Type']
  }
  return config
})

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('utilisateur')
      const chemin = router.currentRoute.value.path
      if (chemin !== '/connexion' && chemin !== '/inscription') {
        void router.push({ name: 'connexion' })
      }
    }
    return Promise.reject(error)
  },
)