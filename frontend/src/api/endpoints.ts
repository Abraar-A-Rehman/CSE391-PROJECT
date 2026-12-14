import { http } from './http'
import type {
  AuditAction,
  AuditLog,
  Client,
  DashboardSummary,
  ClientInput,
  ClientStatus,
  Invitation,
  InvitationCreated,
  InvitationPreview,
  Me,
  Note,
  Page,
  Role,
  SessionInfo,
  User,
} from './types'

function query(params: Record<string, string | number | undefined | null>): string {
  const q = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') q.set(k, String(v))
  })
  const s = q.toString()
  return s ? `?${s}` : ''
}

export const authApi = {
  me: () => http.get<Me>('/api/auth/me'),
  login: (email: string, password: string) => http.post<Me>('/api/auth/login', { email, password }),
  logout: () => http.post<void>('/api/auth/logout'),
  registerFirm: (body: { firmName: string; fullName: string; email: string; password: string }) =>
    http.post<Me>('/api/auth/register-firm', body),
  sessions: () => http.get<SessionInfo[]>('/api/auth/sessions'),
  revokeSession: (id: string) => http.delete(`/api/auth/sessions/${encodeURIComponent(id)}`),
  revokeOtherSessions: () => http.post<void>('/api/auth/sessions/revoke-others'),
}

export interface ClientSearch {
  q?: string
  status?: ClientStatus | ''
  tag?: string
  page?: number
  size?: number
  sort?: string
  direction?: 'asc' | 'desc'
}

export const clientsApi = {
  search: (s: ClientSearch) => http.get<Page<Client>>(`/api/clients${query({ ...s })}`),
  get: (id: number) => http.get<Client>(`/api/clients/${id}`),
  create: (body: ClientInput) => http.post<Client>('/api/clients', body),
  update: (id: number, body: ClientInput) => http.put<Client>(`/api/clients/${id}`, body),
  remove: (id: number) => http.delete(`/api/clients/${id}`),
  tags: () => http.get<string[]>('/api/clients/tags'),
  notes: (id: number) => http.get<Note[]>(`/api/clients/${id}/notes`),
  addNote: (id: number, body: string) => http.post<Note>(`/api/clients/${id}/notes`, { body }),
  removeNote: (id: number, noteId: number) => http.delete(`/api/clients/${id}/notes/${noteId}`),
}

export const usersApi = {
  list: () => http.get<User[]>('/api/users'),
  changeRole: (id: number, role: Role) => http.patch<User>(`/api/users/${id}/role`, { role }),
  changeStatus: (id: number, enabled: boolean) => http.patch<User>(`/api/users/${id}/status`, { enabled }),
}

export const invitationsApi = {
  list: () => http.get<Invitation[]>('/api/invitations'),
  create: (email: string, role: Role) => http.post<InvitationCreated>('/api/invitations', { email, role }),
  revoke: (id: number) => http.delete(`/api/invitations/${id}`),
  preview: (token: string) => http.get<InvitationPreview>(`/api/invitations/preview${query({ token })}`),
  accept: (token: string, fullName: string, password: string) =>
    http.post<Me>('/api/invitations/accept', { token, fullName, password }),
}

export const auditApi = {
  search: (s: { action?: AuditAction | ''; entityId?: number; page?: number; size?: number }) =>
    http.get<Page<AuditLog>>(`/api/audit-logs${query({ ...s })}`),
}

export const dashboardApi = {
  summary: () => http.get<DashboardSummary>('/api/dashboard'),
}
