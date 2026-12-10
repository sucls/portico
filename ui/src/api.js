import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({ baseURL: '/', withCredentials: true, timeout: 20000 })

http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const status = error.response?.status
    const body = error.response?.data
    if (status === 401) {
      const redirect = encodeURIComponent(window.location.pathname)
      window.location.href = `/login?redirect=${redirect}`
      return Promise.reject(error)
    }
    if (status === 403) {
      ElMessage.error('无权访问，请联系平台管理员')
      return Promise.reject(error)
    }
    ElMessage.error(body?.message || '请求失败，请稍后重试')
    return Promise.reject(error)
  }
)

export default {
  me: () => http.get('/admin/api/me'),
  overview: () => http.get('/admin/api/overview'),

  clients: (keyword) => http.get('/admin/api/clients', { params: { keyword } }),
  clientDetail: (id) => http.get(`/admin/api/clients/${id}`),
  createClient: (data) => http.post('/admin/api/clients', data),
  updateClient: (id, data) => http.put(`/admin/api/clients/${id}`, data),
  deleteClient: (id) => http.delete(`/admin/api/clients/${id}`),
  rotateSecret: (id) => http.post(`/admin/api/clients/${id}/secret`),
  setClientStatus: (id, status) => http.put(`/admin/api/clients/${id}/status`, { status }),

  users: (params) => http.get('/admin/api/users', { params }),
  userDetail: (id) => http.get(`/admin/api/users/${id}`),
  createUser: (data) => http.post('/admin/api/users', data),
  updateUser: (id, data) => http.put(`/admin/api/users/${id}`, data),
  deleteUser: (id) => http.delete(`/admin/api/users/${id}`),
  resetPassword: (id, data) => http.post(`/admin/api/users/${id}/reset-password`, data),
  setUserStatus: (id, status) => http.put(`/admin/api/users/${id}/status`, { status }),
  unlockUser: (id) => http.post(`/admin/api/users/${id}/unlock`),
  assignRoles: (id, roleIds) => http.put(`/admin/api/users/${id}/roles`, { roleIds }),

  roles: (params) => http.get('/admin/api/roles', { params }),
  createRole: (data) => http.post('/admin/api/roles', data),
  updateRole: (id, data) => http.put(`/admin/api/roles/${id}`, data),
  deleteRole: (id) => http.delete(`/admin/api/roles/${id}`),
  rolePermissionIds: (id) => http.get(`/admin/api/roles/${id}/permissions`),
  assignPermissions: (id, ids) => http.put(`/admin/api/roles/${id}/permissions`, { permissionIds: ids }),

  permissions: (params) => http.get('/admin/api/permissions', { params }),

  orgs: () => http.get('/admin/api/organizations'),
  createOrg: (data) => http.post('/admin/api/organizations', data),
  updateOrg: (id, data) => http.put(`/admin/api/organizations/${id}`, data),
  deleteOrg: (id) => http.delete(`/admin/api/organizations/${id}`),

  sessions: (username) => http.get('/admin/api/sessions', { params: { username } }),
  killSession: (sessionId) => http.delete(`/admin/api/sessions/${sessionId}`),

  scopes: () => http.get('/admin/api/scopes'),
  keys: () => http.get('/admin/api/keys'),
  rotateKey: () => http.post('/admin/api/keys/rotate'),
  idps: () => http.get('/admin/api/idps'),
  createIdp: (body) => http.post('/admin/api/idps', body),
  updateIdp: (id, body) => http.put(`/admin/api/idps/${id}`, body),
  setIdpStatus: (id, status) => http.put(`/admin/api/idps/${id}/status`, { status }),
  deleteIdp: (id) => http.delete(`/admin/api/idps/${id}`),
  userIdentities: (userId) => http.get(`/admin/api/users/${userId}/identities`),
  unbindIdentity: (userId, identityId) => http.delete(`/admin/api/users/${userId}/identities/${identityId}`),
  loginLogs: (params) => http.get('/admin/api/login-logs', { params }),
  auditLogs: (params) => http.get('/admin/api/audit-logs', { params }),
  logout: () => { window.location.href = '/logout' }
}
