import { useState } from 'react'
import { Icon } from '../DashboardUI'

export function CouponRequestForm({ eventId, onEventChange, loading, onIssue, onDuplicateIssue }) {
  const [userId, setUserId] = useState(90001)
  const [idempotencyKey, setIdempotencyKey] = useState(`test-idem-${Date.now()}`)
  const [strategy, setStrategy] = useState('PESSIMISTIC_LOCK')
  const buildRequest = () => ({ couponEventId: eventId, userId: Number(userId), idempotencyKey, strategy })

  return (
    <section className="card request-card">
      <div className="card-header"><div><h2>발급 요청 설정</h2><p>쿠폰 발급 요청 파라미터를 구성합니다.</p></div><span className="badge badge-neutral">ISSUE REQUEST</span></div>
      <div className="form-body">
        <div>
          <label className="field-label">쿠폰 이벤트 선택</label>
          <div className="select-wrap"><select className="field-input" value={eventId} onChange={(e) => onEventChange(Number(e.target.value))}><option value="1">#1 선착순 100명 특별 쿠폰</option></select></div>
          <div className="event-progress">
            <div className="event-progress-head"><span>발급 기간</span><strong>잔여 99 / 100</strong></div>
            <div className="progress-track"><i style={{ width: '99%' }} /></div>
            <small>2026.12.14 09:00 — 2026.12.21 23:59</small>
          </div>
        </div>
        <div className="radio-grid">
          {[['PESSIMISTIC_LOCK','비관적 락','DB 행 잠금 기반 · 안정성 우선','MySQL row lock'],['REDIS_ATOMIC','원자적 재고 차감','Redis 기반 · 처리량 우선','Redis DECR']].map(([value,title,description,code]) => (
            <label key={value} className={`radio-card ${strategy === value ? 'radio-card-active' : ''}`}>
              <input type="radio" checked={strategy === value} onChange={() => setStrategy(value)} />
              <span className="radio-circle"><span /></span>
              <span><strong>{title}</strong><small>{code}</small><em>{description}</em></span>
            </label>
          ))}
        </div>
        <div className="grid-two">
          <div><label className="field-label">사용자 ID</label><input className="field-input" type="number" min="1" value={userId} onChange={(e) => setUserId(e.target.value)} /></div>
          <div><label className="field-label">멱등성 키 (Idempotency Key)</label><div className="input-action"><input className="field-input" value={idempotencyKey} onChange={(e) => setIdempotencyKey(e.target.value)} /><button type="button" onClick={() => setIdempotencyKey(`test-idem-${Date.now()}`)}><Icon name="refresh" size={12} /> 새 키</button></div></div>
        </div>
      </div>
      <div className="form-actions">
        <button className="button button-primary" disabled={loading} onClick={() => onIssue(buildRequest())}><Icon name="bolt" size={15} />단건 발급 요청</button>
        <button className="button button-secondary" disabled={loading} onClick={() => onDuplicateIssue(buildRequest())}><Icon name="copy" size={15} />동시 중복 요청 테스트</button>
      </div>
    </section>
  )
}
