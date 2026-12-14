import { useState } from 'react'
import { JobBadge } from './JobBadge'

export function SettlementTaskTable({ tasks = [], onRetryDue, onRetryOne, onRefresh }) {
  const [filter,setFilter] = useState('ALL')
  const filters = ['ALL','SUCCESS','RETRY_WAIT','DEAD']
  const filtered = filter === 'ALL' ? tasks : tasks.filter(task => {
    if (filter === 'SUCCESS') return task.status === 'COMPLETED'
    if (filter === 'RETRY_WAIT') return task.status === 'PENDING' || task.status === 'FAILED' || task.status === 'PROCESSING'
    return task.status === 'DEAD' || task.status === 'DEAD_LETTER'
  })
  const count = type => type === 'ALL' ? tasks.length : tasks.filter(task => type === 'SUCCESS' ? task.status === 'COMPLETED' : type === 'RETRY_WAIT' ? ['PENDING','FAILED','PROCESSING'].includes(task.status) : ['DEAD','DEAD_LETTER'].includes(task.status)).length

  return <section className="card task-card"><div className="card-header task-header"><div><h2>정산·알림 작업 내역</h2><p>후속 정산 작업 상태와 재처리 이력</p></div><div className="task-actions"><button className="button button-secondary" onClick={onRefresh}>새로고침</button><button className="button button-primary" onClick={onRetryDue}>실패 건 일괄 재처리</button></div></div>
    <div className="filter-row"><div className="filter-tabs">{filters.map(item => <button key={item} className={filter===item?'active':''} onClick={()=>setFilter(item)}>{item}<span>{count(item)}</span></button>)}</div></div>
    <table className="admin-table"><thead><tr><th>작업 ID</th><th>작업 유형</th><th>상태</th><th>재시도 횟수</th><th>다음 재시도</th><th>오류 사유</th><th>처리</th></tr></thead><tbody>{filtered.length ? filtered.map(task => <tr key={task.id}><td>#{task.id}</td><td><span className="job-type">{task.taskType}</span></td><td><JobBadge status={task.status}/></td><td>{task.retryCount}</td><td>{task.nextRetryAt || '-'}</td><td>{task.lastError || '-'}</td><td><button className="retry-button" onClick={()=>onRetryOne(task.id)}>재시도</button></td></tr>) : <tr><td colSpan="7" className="empty-row">표시할 정산 작업이 없습니다.</td></tr>}</tbody></table>
  </section>
}
