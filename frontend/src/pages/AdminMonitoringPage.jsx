import { useEffect, useMemo, useState } from 'react'
import { Badge, Icon } from '../components/DashboardUI'
import { getAdminSummary, getSettlementTasks, retryDueSettlementTasks, retrySettlementTask } from '../api/couponApi'

const initialJobs = []

const FILTER_TABS = [['ALL','전체'],['SUCCESS','성공'],['RETRY_WAIT','재시도 대기'],['DEAD','최종 실패']]

function KpiCard({ eyebrow,title,value,badge,footer }) {
  return <section className="card kpi-card"><div className="kpi-head"><div><p>{eyebrow}</p><h2>{title}</h2></div>{badge}</div><div className="kpi-value">{value}</div><div className="kpi-footer">{footer}</div></section>
}

function JobBadge({ status }) {
  const config = { SUCCESS:['success','SUCCESS'], RETRY_WAIT:['warning','RETRY_WAIT'], DEAD:['danger','DEAD'] }
  return <Badge status={config[status]?.[0] || 'neutral'} dot>{config[status]?.[1] || status}</Badge>
}

export default function AdminMonitoringPage() {
  const [jobs,setJobs] = useState(initialJobs)
  const [filter,setFilter] = useState('ALL')
  const [refreshing,setRefreshing] = useState(false)
  const [summary,setSummary] = useState(null)
  const [loadError,setLoadError] = useState(null)
  const visibleJobs = useMemo(() => filter==='ALL'?jobs:jobs.filter(job=>job.status===filter), [jobs,filter])

  const refresh = async () => {
    setRefreshing(true)
    try {
      const [nextSummary, nextTasks] = await Promise.all([
        getAdminSummary(1),
        getSettlementTasks(1),
      ])
      setSummary(nextSummary)
      setLoadError(null)
      setJobs(nextTasks.map(task => ({
        id: task.id,
        issueId: task.couponIssueId,
        userId: task.userId ?? '-',
        type: task.taskType,
        status: task.status === 'COMPLETED' ? 'SUCCESS'
          : task.status === 'DEAD_LETTER' ? 'DEAD'
          : ['PENDING', 'PROCESSING', 'FAILED'].includes(task.status) ? 'RETRY_WAIT'
          : task.status,
        retries: task.retryCount,
        error: task.lastError || '—',
        updatedAt: task.updatedAt ? new Date(task.updatedAt).toLocaleString('ko-KR') : '-',
      })))
    } catch (error) {
      console.error('운영 데이터 조회 실패:', error)
      setLoadError(error?.message || '운영 데이터를 불러오지 못했습니다.')
    }
    window.setTimeout(()=>setRefreshing(false),600)
  }
  useEffect(()=>{ refresh() }, [])

  const retryJob = async (id) => {
    setJobs(items=>items.map(job=>job.id===id?{...job,status:'RETRY_WAIT',error:'재처리 요청이 큐에 등록되었습니다.',updatedAt:'방금 전'}:job))
    if (Number.isFinite(Number(id))) {
      try { await retrySettlementTask(Number(id)) } catch (error) { console.error('단건 재시도 실패:', error); setLoadError(error?.message || '단건 재시도에 실패했습니다.') }
    }
    window.setTimeout(async()=>{ await refresh(); },900)
  }

  const retryAll = async () => {
    const failedIds = jobs.filter(job=>job.status==='DEAD').map(job=>job.id)
    setJobs(items=>items.map(job=>failedIds.includes(job.id)?{...job,status:'RETRY_WAIT',error:'일괄 재처리 대기 중',updatedAt:'방금 전'}:job))
    try { await retryDueSettlementTasks() } catch (error) { console.error('일괄 재시도 실패:', error); setLoadError(error?.message || '일괄 재시도에 실패했습니다.') }
    window.setTimeout(async()=>{ await refresh(); },1000)
  }

  const remaining = summary?.remainingQuantity ?? 42
  const issued = summary?.issuedCount ?? 58
  const completed = summary?.completedTaskCount ?? 53

  return <main className="admin-page">
    <div className="admin-heading"><div><div className="eyebrow"><span>OPERATIONS</span><i/><span className="muted">UPDATED JUST NOW</span></div><h1>운영 및 정산·알림 모니터링</h1><p>발급 이후 비동기 작업과 외부 연동 상태를 실시간으로 확인합니다.</p></div><div className="live-status"><i/>실시간 연결됨</div></div>
    {loadError && <div className="card error-card" role="alert"><strong>데이터 연동 오류</strong><p>{loadError}</p></div>}
    <div className="kpi-grid">
      <KpiCard eyebrow="REMAINING" title="남은 쿠폰 수량" value={<><b>{remaining}</b><span> / 100개</span></>} badge={<Badge status="success">OPEN</Badge>} footer={<><div className="progress-mini"><i style={{width:`${Math.min(100,remaining)}%`}} /></div><span>{remaining}%</span></>}/>
      <KpiCard eyebrow="ISSUANCE" title="총 발급 성공 건수" value={<><b>{issued}</b><span>건</span></>} badge={<span className="kpi-icon kpi-blue"><Icon name="coupon"/></span>} footer={<><span>중복 차단</span><strong className="danger-text">12건</strong></>}/>
      <KpiCard eyebrow="ASYNC JOBS" title="정산·알림 처리 현황" value={<><b>{completed}</b><span>건 성공</span></>} badge={<span className="kpi-icon kpi-green"><Icon name="check"/></span>} footer={<><span className="warning-text">대기 {summary?.pendingTaskCount ?? 2}건</span><i className="divider"/><span className="danger-text">실패 {summary?.failedTaskCount ?? 3}건</span></>}/>
      <KpiCard eyebrow="CIRCUIT BREAKER" title="외부 연동 상태" value={<span className="circuit-ok">CLOSED · 정상</span>} badge={<Badge status="success" dot>HEALTHY</Badge>} footer={<><Icon name="alert" size={14}/><span>최근 1분 이상 징후 없음</span></>}/>
    </div>

    <section className="card task-card">
      <div className="task-toolbar"><div className="filter-tabs">{FILTER_TABS.map(([value,label])=><button key={value} onClick={()=>setFilter(value)} className={filter===value?'active':''}>{label}<span>{value==='ALL'?jobs.length:jobs.filter(job=>job.status===value).length}</span></button>)}</div><div className="task-actions"><button className="button button-secondary small-button" onClick={refresh}><span className={refreshing?'spinning':''}><Icon name="refresh" size={15}/></span>새로고침</button><button className="button button-primary small-button" onClick={retryAll}><Icon name="refresh" size={15}/>실패 건 일괄 수동 재처리</button></div></div>
      <div className="task-subhead"><div><h2>정산·알림 작업 내역</h2><p>비동기 워커의 최근 처리 결과와 재시도 상태입니다.</p></div><span>총 {visibleJobs.length}건 표시</span></div>
      <div className="table-scroll"><table className="admin-table"><thead><tr><th>작업 ID</th><th>연결 발급 ID</th><th>사용자 ID</th><th>작업 유형</th><th>현재 상태</th><th>재시도</th><th>마지막 에러 사유</th><th>업데이트 시각</th><th className="action-col">액션</th></tr></thead><tbody>{visibleJobs.map(job=><tr key={job.id}><td className="job-id">{job.id}</td><td className="mono muted-text">{job.issueId}</td><td className="mono">{job.userId}</td><td><span className="job-type">{job.type}</span></td><td><JobBadge status={job.status}/></td><td><span className={job.retries===3?'retry-dead': 'retry-normal'}>{job.retries}/3</span></td><td className={`error-cell ${job.error==='—'?'empty-error':''}`} title={job.error}>{job.error}</td><td className="muted-text nowrap">{job.updatedAt}</td><td className="action-col">{job.status!=='SUCCESS'?<button className="retry-button" onClick={()=>retryJob(job.id)} disabled={job.status==='RETRY_WAIT'}>{job.status==='RETRY_WAIT'?'처리 대기중':'단건 재시도'}</button>:<span className="complete-label">완료</span>}</td></tr>)}</tbody></table></div>
      <div className="task-footer"><span>마지막 데이터 동기화: 방금 전</span><span>Worker polling interval: 5s</span></div>
    </section>
  </main>
}
