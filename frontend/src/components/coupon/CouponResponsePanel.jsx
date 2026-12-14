import { Badge, Icon } from '../DashboardUI'

export function CouponResponsePanel({ latest, history, onClear }) {
  const ok = latest && latest.status >= 200 && latest.status < 300
  return (
    <section className="grid response-grid">
      <div className="card response-card">
        <div className="card-header"><div><h2>실행 결과</h2><p>최근 발급 응답 요약</p></div>{latest && <div className="actions"><Badge status={ok ? 'success' : 'danger'} dot>{ok ? `HTTP ${latest.status}` : 'HTTP ERROR'}</Badge><span className="duration"><Icon name="clock" size={12}/>{latest.durationMs} ms</span></div>}</div>
        {latest?.response && <div className="result-banner"><Icon name={latest.response.duplicated ? 'copy' : 'check'} size={15}/><div><strong>{latest.response.duplicated ? '중복 요청 방어됨' : '쿠폰 발급 완료'}</strong><small>잔여 수량 {latest.response.remainingQuantity} · 전략 {latest.response.strategy}</small></div></div>}
        {latest?.error && <div className="result-banner result-banner-error"><Icon name="alert" size={15}/><div><strong>요청 실패</strong><small>{latest.error}</small></div></div>}
        <div className="code-viewer"><div className="code-toolbar"><span>RESPONSE JSON</span><i /></div><pre>{latest ? JSON.stringify(latest.response || { error: latest.error }, null, 2) : '{\n  "message": "실행 결과가 없습니다."\n}'}</pre></div>
      </div>
      <div className="card history-card">
        <div className="card-header"><div><h2>최근 실행 히스토리</h2><p>최근 10건</p></div><button className="text-button" onClick={onClear}><Icon name="refresh" size={13}/>기록 지우기</button></div>
        <table><thead><tr><th>실행 시각</th><th>상태</th><th>소요 시간</th><th>멱등성 키</th></tr></thead><tbody>{history.length ? history.slice(0,10).map((item)=><tr key={item.id}><td>{item.timestamp}</td><td><Badge status={item.status>=200&&item.status<300?'success':'danger'}>{item.status || 'ERR'}</Badge></td><td className="duration">{item.durationMs} ms</td><td><code>{item.request.idempotencyKey}</code></td></tr>) : <tr><td colSpan="4" className="empty-row">실행 기록이 없습니다.</td></tr>}</tbody></table>
      </div>
    </section>
  )
}
