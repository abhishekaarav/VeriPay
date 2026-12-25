import { useEffect } from 'react'
import { useDispatch, useSelector } from 'react-redux'
import { Navigate, Route, Routes } from 'react-router-dom'
import { announce } from '@/store/uiSlice'
import AuthLayout from '@/components/layout/AuthLayout'
import WalletLayout from '@/components/layout/WalletLayout'
import LoginPage from '@/pages/auth/LoginPage'
import RegisterPage from '@/pages/auth/RegisterPage'
import MpinPage from '@/pages/auth/MpinPage'
import DashboardPage from '@/pages/dashboard/DashboardPage'
import PaymentsPage from '@/pages/payments/PaymentsPage'
import RequestsPage from '@/pages/payments/RequestsPage'
import SplitPage from '@/pages/payments/SplitPage'
import AutoPayPage from '@/pages/payments/AutoPayPage'
import TransactionsPage from '@/pages/transactions/TransactionsPage'
import DisputesPage from '@/pages/transactions/DisputesPage'
import AnalyticsPage from '@/pages/analytics/AnalyticsPage'
import AdminPage from '@/pages/admin/AdminPage'

export default function AppRoutes() {
  const user = useSelector(s => s.auth.user)
  const { toast, theme } = useSelector(s => s.ui)
  const dispatch = useDispatch()
  useEffect(() => {
    document.documentElement.classList.toggle('dark', theme === 'dark')
    localStorage.setItem('veripay-theme',theme)
  }, [theme])
  useEffect(() => {
    if (!toast) return
    const timer = setTimeout(() => dispatch(announce('')), 3500)
    return () => clearTimeout(timer)
  }, [toast,dispatch])
  const login = <Navigate to="/login" replace/>
  return <>
    <Routes>
      <Route element={<AuthLayout/>}>
        <Route path="/login" element={<LoginPage/>}/>
        <Route path="/register" element={<RegisterPage/>}/>
        <Route path="/setup" element={user ? <MpinPage/> : login}/>
      </Route>
      <Route element={user ? <WalletLayout key={user.id}/> : login}>
        <Route index element={<DashboardPage/>}/>
        <Route path="/payments" element={<PaymentsPage/>}/>
        <Route path="/requests" element={<RequestsPage/>}/>
        <Route path="/split" element={<SplitPage/>}/>
        <Route path="/autopay" element={<AutoPayPage/>}/>
        <Route path="/transactions" element={<TransactionsPage/>}/>
        <Route path="/disputes" element={<DisputesPage/>}/>
        <Route path="/analytics" element={<AnalyticsPage/>}/>
        {user?.role === 'ROLE_ADMIN' && <Route path="/admin" element={<AdminPage/>}/>}
      </Route>
      <Route path="*" element={<Navigate to="/" replace/>}/>
    </Routes>
    {toast && <div className="toast" role="status">{toast}</div>}
  </>
}
