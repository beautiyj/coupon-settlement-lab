import { useEffect, useState } from 'react'
import AdminMonitoringPage from './pages/AdminMonitoringPage'
import CouponIssuePage from './pages/CouponIssuePage'
import { Icon } from './components/DashboardUI'

function AppHeader({ page, navigate }) {
  return (
    <header className="app-header-main">
      <div className="app-header-inner">
        <button className="brand-button" onClick={() => navigate('/')} aria-label="홈으로 이동">
          <span className="brand-icon"><Icon name="coupon" size={20} /></span>
          <span><strong>Coupon & Settlement Lab</strong><small>API OPERATIONS CONSOLE</small></span>
        </button>
        <nav className="header-tabs" aria-label="주요 메뉴">
          <button onClick={() => navigate('/')} className={`nav-tab ${page === 'test' ? 'nav-tab-active' : ''}`}>1. 쿠폰 발급 테스트</button>
          <button onClick={() => navigate('/admin')} className={`nav-tab ${page === 'admin' ? 'nav-tab-active' : ''}`}>2. 운영·정산 모니터링</button>
        </nav>
      </div>
    </header>
  )
}

export default function App() {
  const [path, setPath] = useState(window.location.pathname)
  useEffect(() => {
    const handlePopState = () => setPath(window.location.pathname)
    window.addEventListener('popstate', handlePopState)
    return () => window.removeEventListener('popstate', handlePopState)
  }, [])
  const navigate = (nextPath) => {
    if (nextPath !== path) window.history.pushState({}, '', nextPath)
    setPath(nextPath)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }
  const page = path === '/admin' ? 'admin' : 'test'
  return <div className="app-shell"><AppHeader page={page} navigate={navigate}/>{page === 'admin' ? <AdminMonitoringPage/> : <CouponIssuePage/>}</div>
}
