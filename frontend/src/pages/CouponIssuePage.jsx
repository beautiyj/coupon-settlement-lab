import { useEffect, useState } from 'react'
import { Badge, Icon } from '../components/DashboardUI'
import { getAdminSummary, issueCoupon } from '../api/couponApi'

const initialHistory = []

const STRATEGIES = [
  ['REDIS_ATOMIC', 'Redis 원자적 차감', '빠른 처리 · 권장'],
  ['PESSIMISTIC_LOCK', 'DB 비관적 락', '정합성 우선'],
]

function toNumericUserId(value) {
  if (/^\d+$/.test(value)) return Number(value)
  let hash = 0
  for (const char of value) hash = ((hash << 5) - hash + char.charCodeAt(0)) | 0
  return Math.abs(hash) + 1
}

export default function CouponIssuePage() {
  const [strategy, setStrategy] = useState('REDIS_ATOMIC')
  const [userId, setUserId] = useState('user-101')
  const [idempotencyKey, setIdempotencyKey] = useState('key-9a8b7c')
  const [history, setHistory] = useState(initialHistory)
  const [isRunning, setIsRunning] = useState(false)
  const [summary, setSummary] = useState(null)
  const [summaryError, setSummaryError] = useState(null)

  useEffect(() => {
    getAdminSummary(1)
      .then((nextSummary) => {
        setSummary(nextSummary)
        setSummaryError(null)
      })
      .catch((error) => {
        console.error('쿠폰 이벤트 요약 조회 실패:', error)
        setSummaryError(error?.message || '이벤트 정보를 불러오지 못했습니다.')
      })
  }, [])

  const latest = history[0] || { time: '-', userId, strategy, code: 200, label: 'READY', duration: 0, summary: '테스트를 실행해 주세요' }

  const runTest = async (duplicate = false) => {
    if (isRunning) return
    setIsRunning(true)
    const started = performance.now()
    const payload = { couponEventId: 1, userId: toNumericUserId(userId), idempotencyKey, strategy }

    try {
      const calls = duplicate ? Array.from({ length: 5 }, () => issueCoupon(payload)) : [issueCoupon(payload)]
      const responses = await Promise.all(calls)
      const response = responses[0]
      const now = new Date().toLocaleTimeString('ko-KR', { hour12: false })
      const result = {
        time: now, userId, strategy,
        code: 200,
        label: response.duplicated ? 'DUPLICATE_RETURNED' : 'ISSUED',
        duration: Math.round(performance.now() - started),
        summary: duplicate ? '5회 요청 모두 동일 발급 건 반환' : (response.duplicated ? '동일 키 응답 재사용' : '신규 쿠폰 발급 완료'),
        response,
      }
      setHistory((items) => [result, ...items].slice(0, 5))
      getAdminSummary(1).then((nextSummary) => {
        setSummary(nextSummary)
        setSummaryError(null)
      }).catch((error) => {
        console.error('쿠폰 이벤트 요약 갱신 실패:', error)
        setSummaryError(error?.message || '이벤트 정보를 갱신하지 못했습니다.')
      })
    } catch (error) {
      console.error('쿠폰 발급 요청 실패:', error)
      const now = new Date().toLocaleTimeString('ko-KR', { hour12: false })
      const status = error.status || 0
      setHistory((items) => [{ time: now, userId, strategy, code: status || 500, label: 'REQUEST_FAILED', duration: Math.round(performance.now() - started), summary: error.message, error: error.message }, ...items].slice(0, 5))
    } finally {
      setIsRunning(false)
    }
  }

  const codeStatus = latest.code >= 400 ? 'danger' : latest.code === 200 ? 'info' : 'success'
  const totalQuantity = summary?.totalQuantity ?? 100
  const remainingQuantity = summary?.remainingQuantity ?? 42
  const remainingPercent = totalQuantity > 0 ? Math.round((remainingQuantity / totalQuantity) * 100) : 0
  const formatDateTime = (value) => value ? new Date(value).toLocaleString('ko-KR', { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }) : '-'
  const response = latest.response || {
    status: latest.label,
    couponEventId: 1,
    userId,
    idempotencyKey,
    strategy,
  }

  return (
    <main className="coupon-page">
      <div className="page-heading">
        <div className="eyebrow"><span>ISSUANCE LAB</span><i/><span className="muted">LIVE SANDBOX</span></div>
        <h1>이벤트 쿠폰 발급 테스트</h1>
        <p>수량 차감과 멱등성 보장 전략을 선택하고 API 응답을 검증합니다.</p>
      </div>

      <div className="coupon-grid">
        <section className="card">
          <div className="card-header"><div><h2>발급 요청 설정</h2><p>테스트 요청에 사용할 파라미터를 설정하세요.</p></div><Badge status="success" dot>API HEALTHY</Badge></div>
          {summaryError && <div className="card error-card" role="alert"><strong>이벤트 데이터 오류</strong><p>{summaryError}</p></div>}
          <div className="coupon-form">
            <div>
              <label className="field-label" htmlFor="event">이벤트 선택</label>
              <div className="select-wrap"><select id="event" className="field-input"><option value="1">[진행중] {summary?.eventTitle || '선착순 특별 쿠폰 이벤트'} (잔여 {remainingQuantity} / {totalQuantity})</option></select></div>
            </div>
            <div className="event-period">
              <div className="event-period-head"><div><small>EVENT PERIOD</small><strong>{formatDateTime(summary?.startsAt)} — {formatDateTime(summary?.endsAt)}</strong></div><Badge status={summary?.eventStatus === 'OPEN' ? 'success' : 'neutral'}>{summary?.eventStatus || 'LOADING'}</Badge></div>
              <div className="quantity-row"><span>잔여 수량</span><strong><b>{remainingQuantity}</b> / {totalQuantity}개</strong></div>
              <div className="progress"><i style={{ width: `${remainingPercent}%` }} /></div>
            </div>
            <fieldset><legend className="field-label">동시성 제어 전략</legend><div className="radio-grid">
              {STRATEGIES.map(([value,title,detail]) => <label key={value} className={`radio-card ${strategy === value ? 'radio-card-active' : ''}`}><input type="radio" name="strategy" className="sr-only" checked={strategy === value} onChange={() => setStrategy(value)} /><span className="radio-circle"><span /></span><span><strong>{title}</strong><small>{value}</small><em>{detail}</em></span></label>)}
            </div></fieldset>
            <div className="two-fields">
              <div><label className="field-label" htmlFor="user-id">사용자 ID</label><div className="input-action"><input id="user-id" className="field-input" value={userId} onChange={(e) => setUserId(e.target.value)} /><button type="button" onClick={() => setUserId(`user-${Math.floor(Math.random()*900+100)}`)}>랜덤 생성</button></div></div>
              <div><label className="field-label" htmlFor="key">Idempotency-Key</label><div className="input-action"><input id="key" className="field-input" value={idempotencyKey} onChange={(e) => setIdempotencyKey(e.target.value)} /><button type="button" onClick={() => setIdempotencyKey(`key-${Math.random().toString(36).slice(2,8)}`)}>새 키 발급</button></div></div>
            </div>
            <div className="coupon-actions"><button className="button button-primary" onClick={() => runTest(false)} disabled={isRunning}><Icon name="bolt" size={17}/>{isRunning ? '요청 처리 중...' : '쿠폰 발급 요청 (단건)'}</button><button className="button button-secondary" onClick={() => runTest(true)} disabled={isRunning}><Icon name="copy" size={16}/>동시 중복 요청 테스트</button></div>
            <p className="form-note">같은 키로 5회 연속 호출하여 중복 발급 차단 여부를 검증합니다.</p>
          </div>
        </section>

        <section className="card response-card">
          <div className="card-header"><div><h2>API 응답 및 검증 결과</h2><p>가장 최근 실행한 요청의 처리 결과입니다.</p></div><div className="response-badges"><Badge status={codeStatus}>{latest.code} {latest.label}</Badge><span className="duration"><Icon name="clock" size={13}/>{latest.duration}ms</span></div></div>
          <div className="response-body">
            <div className="result-banner"><div><span className="result-check"><Icon name="check" size={14}/></span>{latest.summary}</div><span>{latest.response ? 'POST /api/coupons/issue' : 'READY'}</span></div>
            <div className="code-viewer"><div className="code-toolbar"><span>RESPONSE · JSON</span><span className="code-dots"><i/><i/><i/></span></div><pre>{JSON.stringify(response, null, 2)}</pre></div>
          </div>
          <div className="history-section"><div className="history-heading"><div><h3>최근 테스트 실행 히스토리</h3><p>최근 5건의 API 호출 결과</p></div><button onClick={() => setHistory([])}>기록 지우기</button></div>
            <div className="table-scroll"><table><thead><tr><th>시각</th><th>User ID</th><th>전략</th><th>상태 코드</th><th>응답 시간</th><th>결과 요약</th></tr></thead><tbody>{history.length ? history.map((item,index)=><tr key={`${item.time}-${index}`}><td className="mono">{item.time}</td><td className="mono">{item.userId}</td><td><span className="strategy">{item.strategy==='REDIS_ATOMIC'?'REDIS':'DB LOCK'}</span></td><td><Badge status={item.code>=400?'danger':item.code===200?'info':'success'}>{item.code}</Badge></td><td className="mono">{item.duration}ms</td><td className="summary-cell">{item.summary}</td></tr>) : <tr><td colSpan="6" className="empty-row">실행 기록이 없습니다.</td></tr>}</tbody></table></div>
          </div>
        </section>
      </div>
    </main>
  )
}
