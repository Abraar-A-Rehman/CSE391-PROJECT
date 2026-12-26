import { BrowserRouter, Navigate, Route, Routes } from 'react-router'
import { AuthProvider } from './auth/AuthContext'
import { GuestOnly, RequireAdmin, RequireAuth, RequireClient, RequireStaff } from './auth/guards'
import { Layout } from './components/Layout'
import { ToastProvider } from './components/Toast'
import { DashboardPage } from './pages/DashboardPage'
import { ThemeProvider } from './theme/ThemeContext'
import { PortalLayout } from './components/PortalLayout'
import { CaseDetailPage } from './pages/CaseDetailPage'
import { CaseFormPage } from './pages/CaseFormPage'
import { CasesPage } from './pages/CasesPage'
import { CaseTypesPage } from './pages/CaseTypesPage'
import { PortalCaseDetailPage } from './pages/PortalCaseDetailPage'
import { PortalCasesPage } from './pages/PortalCasesPage'
import { AcceptInvitePage } from './pages/AcceptInvitePage'
import { AccountPage } from './pages/AccountPage'
import { AuditLogPage } from './pages/AuditLogPage'
import { ClientDetailPage } from './pages/ClientDetailPage'
import { ClientFormPage } from './pages/ClientFormPage'
import { ClientsPage } from './pages/ClientsPage'
import { LoginPage } from './pages/LoginPage'
import { NotFoundPage } from './pages/NotFoundPage'
import { RegisterPage } from './pages/RegisterPage'
import { TeamPage } from './pages/TeamPage'

export default function App() {
  return (
    <ThemeProvider>
      <ToastProvider>
        <AuthProvider>
          <BrowserRouter>
        <Routes>
          <Route element={<GuestOnly />}>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
          </Route>
          <Route path="/accept-invite" element={<AcceptInvitePage />} />

          <Route element={<RequireAuth />}>
            {/* Client portal: CLIENT logins only */}
            <Route element={<RequireClient />}>
              <Route element={<PortalLayout />}>
                <Route path="/portal" element={<PortalCasesPage />} />
                <Route path="/portal/cases/:id" element={<PortalCaseDetailPage />} />
                <Route path="/portal/account" element={<AccountPage />} />
              </Route>
            </Route>

            <Route element={<RequireStaff />}>
              <Route element={<Layout />}>
                <Route path="/" element={<Navigate to="/dashboard" replace />} />
                <Route path="/dashboard" element={<DashboardPage />} />
                <Route path="/clients" element={<ClientsPage />} />
                <Route path="/clients/new" element={<ClientFormPage />} />
                <Route path="/clients/:id" element={<ClientDetailPage />} />
                <Route path="/clients/:id/edit" element={<ClientFormPage />} />
                <Route path="/cases" element={<CasesPage />} />
                <Route path="/cases/new" element={<CaseFormPage />} />
                <Route path="/cases/:id" element={<CaseDetailPage />} />
                <Route path="/cases/:id/edit" element={<CaseFormPage />} />
                <Route path="/account" element={<AccountPage />} />
                <Route element={<RequireAdmin />}>
                  <Route path="/team" element={<TeamPage />} />
                  <Route path="/audit" element={<AuditLogPage />} />
                  <Route path="/case-types" element={<CaseTypesPage />} />
                </Route>
                <Route path="*" element={<NotFoundPage />} />
              </Route>
            </Route>
          </Route>
        </Routes>
          </BrowserRouter>
        </AuthProvider>
      </ToastProvider>
    </ThemeProvider>
  )
}
