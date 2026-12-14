import { Icon } from '../DashboardUI'

export function KpiCard({ title, value, suffix, description, icon, tone='neutral' }) {
  return <article className="card kpi-card"><div className="kpi-head"><span>{title}</span><span className={`kpi-icon kpi-${tone}`}><Icon name={icon} size={16}/></span></div><div className="kpi-value"><b>{value}</b>{suffix && <span>{suffix}</span>}</div>{description && <small>{description}</small>}</article>
}
