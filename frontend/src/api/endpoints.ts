import { http } from './http'
import type {
  ArchiveView,
  Assignee,
  AuditAction,
  Case,
  CaseCreateInput,
  CaseEvent,
  CaseStatus,
  CaseType,
  CaseTypeInput,
  CaseUpdateInput,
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
  PortalCase,
  PortalCaseDetail,
  PortalUser,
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
  archived?: ArchiveView
  page?: number
  size?: number
  sort?: string
  direction?: 'asc' | 'desc'
}

export const clientsApi = {
  search: (s: ClientSearch) => http.get<Page<Client>>(`/api/clients${query({ ...s })}`),
  /** Every client that is not archived, by name. The API returns at most 100 per page, so this reads all pages. */
  allActive: async (): Promise<Client[]> => {
    const all: Client[] = []
    for (let page = 0; ; page++) {
      const result = await clientsApi.search({ page, size: 100, sort: 'name', direction: 'asc' })
      all.push(...result.items)
      if (page + 1 >= result.totalPages) return all
    }
  },
  get: (id: number) => http.get<Client>(`/api/clients/${id}`),
  create: (body: ClientInput) => http.post<Client>('/api/clients', body),
  update: (id: number, body: ClientInput) => http.put<Client>(`/api/clients/${id}`, body),
  remove: (id: number) => http.delete(`/api/clients/${id}`),
  tags: () => http.get<string[]>('/api/clients/tags'),
  notes: (id: number) => http.get<Note[]>(`/api/clients/${id}/notes`),
  addNote: (id: number, body: string) => http.post<Note>(`/api/clients/${id}/notes`, { body }),
  removeNote: (id: number, noteId: number) => http.delete(`/api/clients/${id}/notes/${noteId}`),
  archive: (id: number) => http.post<Client>(`/api/clients/${id}/archive`),
  restore: (id: number) => http.post<Client>(`/api/clients/${id}/restore`),
  portalUsers: (id: number) => http.get<PortalUser[]>(`/api/clients/${id}/portal-users`),
  invitePortalUser: (id: number, email: string) =>
    http.post<InvitationCreated>(`/api/clients/${id}/portal-invitations`, { email }),
}

export interface CaseSearch {
  q?: string
  status?: CaseStatus | ''
  typeId?: number | ''
  clientId?: number
  archived?: ArchiveView
  page?: number
  size?: number
  sort?: string
  direction?: 'asc' | 'desc'
}

export const casesApi = {
  search: (s: CaseSearch) => http.get<Page<Case>>(`/api/cases${query({ ...s })}`),
  get: (id: number) => http.get<Case>(`/api/cases/${id}`),
  create: (body: CaseCreateInput) => http.post<Case>('/api/cases', body),
  update: (id: number, body: CaseUpdateInput) => http.put<Case>(`/api/cases/${id}`, body),
  changeStatus: (id: number, status: CaseStatus) => http.post<Case>(`/api/cases/${id}/status`, { status }),
  history: (id: number) => http.get<CaseEvent[]>(`/api/cases/${id}/history`),
  addNote: (id: number, body: string, visibleToClient: boolean) =>
    http.post<CaseEvent>(`/api/cases/${id}/notes`, { body, visibleToClient }),
  archive: (id: number) => http.post<Case>(`/api/cases/${id}/archive`),
  restore: (id: number) => http.post<Case>(`/api/cases/${id}/restore`),
  assignees: () => http.get<Assignee[]>('/api/cases/assignees'),
}

export const caseTypesApi = {
  list: () => http.get<CaseType[]>('/api/case-types'),
  create: (body: CaseTypeInput) => http.post<CaseType>('/api/case-types', body),
  update: (id: number, body: CaseTypeInput) => http.put<CaseType>(`/api/case-types/${id}`, body),
  remove: (id: number) => http.delete(`/api/case-types/${id}`),
}

/** Client portal (CLIENT logins only). */
export const portalApi = {
  cases: () => http.get<PortalCase[]>('/api/portal/cases'),
  case: (id: number) => http.get<PortalCaseDetail>(`/api/portal/cases/${id}`),
}

export const usersApi = {
  list: () => http.get<User[]>('/api/users'),
  changeRole: (id: number, role: Role) => http.patch<User>(`/api/users/${id}/role`, { role }),
  changeStatus: (id: number, enabled: boolean) => http.patch<User>(`/api/users/${id}/status`, { enabled }),
}

export const invitationsApi = {
  list: () => http.get<Invitation[]>('/api/invitations'),
  /** clientId is needed for (and only for) the CLIENT role. */
  create: (email: string, role: Role, clientId: number | null) =>
    http.post<InvitationCreated>('/api/invitations', { email, role, clientId }),
  revoke: (id: number) => http.delete(`/api/invitations/${id}`),
  preview: (token: string) => http.get<InvitationPreview>(`/api/invitations/preview${query({ token })}`),
  accept: (token: string, fullName: string, password: string) =>
    http.post<Me>('/api/invitations/accept', { token, fullName, password }),
}

export const auditApi = {
  search: (s: { action?: AuditAction | ''; entityType?: 'CLIENT' | 'CASE'; entityId?: number; page?: number; size?: number }) =>
    http.get<Page<AuditLog>>(`/api/audit-logs${query({ ...s })}`),
}

export const dashboardApi = {
  summary: () => http.get<DashboardSummary>('/api/dashboard'),
}
