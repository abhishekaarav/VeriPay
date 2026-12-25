import { Outlet, Link } from 'react-router-dom'
import Brand from '@/components/common/Brand'
import { ThemeButton } from './Navbar'

export default function AuthLayout() {
  return <div className="auth-layout">
    <header className="row w-full px-5 py-5 sm:px-10"><Link to="/"><Brand/></Link><ThemeButton/></header>
    <main className="flex flex-1 items-center justify-center p-4 pb-20">
      <div className="panel w-full max-w-[450px] sm:!p-9"><Outlet/></div>
    </main>
  </div>
}
