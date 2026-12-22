// Types mirror the Spring Boot DTOs (com.clientapp.dto.*).

/** ADMIN and MEMBER are staff. CLIENT is a client-portal login linked to one client. */
export type Role = 'ADMIN' | 'MEMBER' | 'CLIENT'
export type ClientStatus = 'LEAD' | 'ACTIVE' | 'INACTIVE'
export type AuditAction =
  | 'CLIENT_CREATED'
  | 'CLIENT_UPDATED'
  | 'CLIENT_DELETED'
  | 'CLIENT_ARCHIVED'
  | 'CLIENT_RESTORED'
  | 'CASE_CREATED'
  | 'CASE_UPDATED'
  | 'CASE_ARCHIVED'
  | 'CASE_RESTORED'

export const CLIENT_STATUSES: readonly ClientStatus[] = ['LEAD', 'ACTIVE', 'INACTIVE']
/** Staff roles an Admin can give an existing user. A client login never becomes staff, or the other way round. */
export const ROLES: readonly Role[] = ['MEMBER', 'ADMIN']
/** Roles that can be chosen when inviting someone. CLIENT also needs a client record. */
export const INVITE_ROLES: readonly Role[] = ['MEMBER', 'ADMIN', 'CLIENT']
export const AUDIT_ACTIONS: readonly AuditAction[] = [
  'CLIENT_CREATED',
  'CLIENT_UPDATED',
  'CLIENT_DELETED',
  'CLIENT_ARCHIVED',
  'CLIENT_RESTORED',
  'CASE_CREATED',
  'CASE_UPDATED',
  'CASE_ARCHIVED',
  'CASE_RESTORED',
]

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
  /** Only for CLIENT (portal) logins: the client record they belong to. */
  client: { id: number; name: string } | null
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
  archived: boolean
  archivedAt: string | null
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
  clientId: number | null
}

export interface Invitation {
  id: number
  email: string
  role: Role
  invitedBy: string
  createdAt: string
  expiresAt: string
  /** Only set for CLIENT invitations. */
  clientId: number | null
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

// ---------- Cases ----------

export type CaseStatus = 'OPEN' | 'IN_PROGRESS' | 'AWAITING_CLIENT' | 'COMPLETED'
export const CASE_STATUSES: readonly CaseStatus[] = ['OPEN', 'IN_PROGRESS', 'AWAITING_CLIENT', 'COMPLETED']

export type CaseEventType = 'CREATED' | 'UPDATED' | 'STATUS_CHANGED' | 'ASSIGNED' | 'NOTE' | 'ARCHIVED' | 'RESTORED'

/** "all" shows active and archived records together. */
export type ArchiveView = 'false' | 'true' | 'all'

export interface Ref {
  id: number
  name: string
}

export interface CaseType {
  id: number
  name: string
  description: string | null
  active: boolean
}

export interface CaseTypeInput {
  name: string
  description: string
  active: boolean
}

export interface Case {
  id: number
  /** Human-readable unique id, e.g. CASE-2026-0001. */
  reference: string
  title: string
  description: string | null
  status: CaseStatus
  statusLabel: string
  /** 25, 50, 75 or 100, derived from the status. */
  progress: number
  caseType: Ref
  client: Ref
  assignedTo: Ref | null
  dueDate: string | null
  archived: boolean
  archivedAt: string | null
  createdBy: string
  version: number
  createdAt: string
  updatedAt: string
}

export interface CaseCreateInput {
  clientId: number
  caseTypeId: number
  title: string
  description: string
  status: CaseStatus
  assignedToId: number | null
  dueDate: string | null
}

export interface CaseUpdateInput {
  caseTypeId: number
  title: string
  description: string
  status: CaseStatus
  assignedToId: number | null
  dueDate: string | null
  version: number
}

export interface CaseEvent {
  id: number
  type: CaseEventType
  actorName: string
  details: string | null
  visibleToClient: boolean
  createdAt: string
}

export interface Assignee {
  id: number
  fullName: string
}

export interface PortalUser {
  id: number
  email: string
  fullName: string
  enabled: boolean
  createdAt: string
}

// ---------- Client portal ----------

export interface PortalCase {
  id: number
  reference: string
  title: string
  description: string | null
  caseType: string
  status: CaseStatus
  statusLabel: string
  progress: number
  contactName: string | null
  dueDate: string | null
  createdAt: string
  updatedAt: string
}

export interface PortalEvent {
  id: number
  type: CaseEventType
  actorName: string
  details: string | null
  createdAt: string
}

export interface PortalCaseDetail {
  caseInfo: PortalCase
  history: PortalEvent[]
}
