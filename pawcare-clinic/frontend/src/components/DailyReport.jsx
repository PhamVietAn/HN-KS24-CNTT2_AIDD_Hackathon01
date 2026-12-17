import { useState } from "react";
import { formatDate, money } from "../format";

export default function DailyReport({ date, report, loading, error, onDateChange, onRefresh }) {
  const [inputDate, setInputDate] = useState(date);
  function submit(event) { event.preventDefault(); if (inputDate === date) onRefresh(); else onDateChange(inputDate); }
  return <section className="card report-card" id="report" aria-labelledby="report-heading" aria-busy={loading}>
    <div className="section-heading report-heading"><div><p className="eyebrow">TỔNG QUAN HOẠT ĐỘNG</p><h2 id="report-heading">Công suất & doanh thu</h2><p className="muted">Theo ngày nhận chuồng · {formatDate(date)}</p></div><form className="report-controls" onSubmit={submit}><label><span className="sr-only">Ngày báo cáo</span><input type="date" value={inputDate} onChange={(event) => setInputDate(event.target.value)} required /></label><button type="submit" className="button secondary" disabled={loading}>Xem báo cáo</button></form></div>
    {error && <p className="inline-error" role="alert">{error}</p>}
    {loading ? <p className="report-loading" role="status">Đang tải báo cáo…</p> : !error && report && <div className="report-grid">
      <div className="capacity-panel"><h3>Công suất chuồng <small>Chỉ tính đơn BOOKED</small></h3>{["SMALL", "LARGE"].map((type) => { const { used, available, total } = report.capacity[type]; return <div className="capacity-item" key={type}><div><strong>{type}</strong><span><b>{used}</b> / {total} chỗ</span></div><div className="capacity-slots" role="img" aria-label={`${type}: ${used} chỗ đã dùng, ${available} chỗ còn trống`}>{Array.from({ length: total }, (_, index) => <span key={index} className={index < used ? "occupied" : ""} />)}</div><small className={available === 0 ? "full-capacity" : "muted"}>{available === 0 ? "Đã hết chỗ" : `Còn ${available} chỗ trống`}</small></div>; })}</div>
      <div className="revenue-panel"><div className="revenue-heading"><h3>Doanh thu thực thu</h3><span className="completed-count">{report.completedCount} đơn hoàn tất</span></div><strong className="revenue-amount">{money(report.netRevenue)}</strong><p className="muted">Từ các đơn COMPLETED nhận chuồng trong ngày</p><dl className="revenue-details"><div><dt>Doanh thu gốc</dt><dd>{money(report.baseRevenue)}</dd></div><div><dt>Phí đổi lịch</dt><dd>+{money(report.totalFees)}</dd></div><div><dt>Giảm giá</dt><dd>−{money(report.totalDiscount)}</dd></div></dl></div>
    </div>}
  </section>;
}
