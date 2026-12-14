// Types mirror the Spring Boot DTOs (com.clientapp.dto.*).

export type Role = 'ADMIN' | 'MEMBER'
export type ClientStatus = 'LEAD' | 'ACTIVE' | 'INACTIVE'
export type AuditAction = 'CLIENT_CREATED' | 'CLIENT_UPDATED' | 'CLIENT_DELETED'

export const CLIENT_STATUSES: readonly ClientStatus[] = ['LEAD', 'ACTIVE', 'INACTIVE']
export const ROLES: readonly Role[] = ['MEMBER', 'ADMIN']
export const AUDIT_ACTIONS: readonly AuditAction[] = ['CLIENT_CREATED', 'CLIENT_UPDATED', 'CLIENT_DELETED']

export interface FirmSummary {
  id: number
  name: string
}

export interface Me {
  id: number
  email: string
  fullName: string
  role: Role
  firm: FirmSummary
}

export interface Page<T> {
  items: T[]
  page: number
  size: number
  totalItems: number
  totalPages: number
}

export interface Client {
  id: number
  name: string
  company: string | null
  email: string | null
  phone: string | null
  address: string | null
  notes: string | null
  tags: string[]
  status: ClientStatus
  createdBy: string
  version: number
  createdAt: string
  updatedAt: string
}

export interface ClientInput {
  name: string
  company: string
  email: string
  phone: string
  address: string
  notes: string
  tags: string[]
  status: ClientStatus
  version?: number
}

export interface Note {
  id: number
  clientId: number
  body: string
  authorId: number
  authorName: string
  createdAt: string
}

export interface User {
  id: number
  email: string
  fullName: string
  role: Role
  enabled: boolean
  createdAt: string
}

export interface Invitation {
  id: number
  email: string
  role: Role
  invitedBy: string
  createdAt: string
  expiresAt: string
}

export interface InvitationCreated {
  invitation: Invitation
  emailSent: boolean
  acceptUrl: string | null
}

export interface InvitationPreview {
  firmName: string
  email: string
  role: Role
  expiresAt: string
}

export interface AuditLog {
  id: number
  actorUserId: number
  actorName: string
  actorEmail: string
  action: AuditAction
  entityType: string
  entityId: number
  entityLabel: string
  changes: string | null
  createdAt: string
}

export interface SessionInfo {
  id: string
  createdAt: string
  lastAccessedAt: string
  userAgent: string | null
  current: boolean
}

export interface FieldError {
  field: string
  message: string
}

/** RFC 9457 Problem Details, as returned by the backend for every error. */
export interface Problem {
  title?: string
  status?: number
  detail?: string
  errors?: FieldError[]
}

export interface DashboardSummary {
  totalClients: number
  byStatus: Record<ClientStatus, number>
  newClientsLast30Days: number
  notesLast30Days: number
  newClientsByWeek: { weekStart: string; count: number }[]
  topTags: { tag: string; count: number }[]
  recentClients: { id: number; name: string; company: string | null; status: ClientStatus; updatedAt: string }[]
  recentNotes: { id: number; clientId: number; clientName: string; authorName: string; excerpt: string; createdAt: string }[]
}
