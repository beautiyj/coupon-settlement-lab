export function AppHeader({ activeTab, onChange }) {
  return (
    <header className="app-header">
      <div className="header-brand"><span className="brand-mark"><svg aria-hidden="true" width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8"><path d="M3 9a3 3 0 0 0 0 6v3h18v-3a3 3 0 0 0 0-6V6H3v3Z"/><path d="M13 9v1m0 4v1"/></svg></span><strong>Coupon Lab</strong></div>
      <nav className="header-tabs">
        <button className={`nav-tab ${activeTab === 'issue' ? 'nav-tab-active' : ''}`} onClick={() => onChange('issue')}>1. 쿠폰 발급 테스트</button>
        <button className={`nav-tab ${activeTab === 'admin' ? 'nav-tab-active' : ''}`} onClick={() => onChange('admin')}>2. 운영·정산 모니터링</button>
      </nav>
      <div className="environment-badge"><i /> LOCAL ENV <b>온라인</b></div>
    </header>
  )
}
