import { formatDate, money, statusLabel } from "../format";

export default function StayTable({ stays, loading, onAction }) {
  return <div className="table-scroll" aria-busy={loading}><table>
    <caption className="sr-only">Danh sách đơn lưu trú và các thao tác</caption>
    <thead><tr><th scope="col">Thú cưng / Chủ nuôi</th><th scope="col">Lịch lưu trú</th><th scope="col">Chi phí</th><th scope="col">Trạng thái</th><th scope="col" className="actions-column">Thao tác</th></tr></thead>
    <tbody>{loading ? <tr><td colSpan="5" className="empty-state">Đang tải danh sách…</td></tr> : stays.length === 0 ? <tr><td colSpan="5" className="empty-state"><strong>Chưa tìm thấy đơn lưu trú</strong><span>Thử thay đổi bộ lọc hoặc tạo một đơn mới.</span></td></tr> : stays.map((stay) => <tr key={stay.id}>
      <td><div className="pet-cell"><span className={`pet-avatar ${stay.kennelType.toLowerCase()}`} aria-hidden="true">{stay.petName.slice(0, 1).toUpperCase()}</span><div><strong>{stay.petName} <small className="order-id">#{stay.id}</small></strong><span>{stay.ownerName}</span></div></div></td>
      <td><strong className="date-text">{formatDate(stay.checkInDate)}</strong><span className="subline"><span className="kennel-tag">{stay.kennelType}</span> {stay.nights} đêm</span></td>
      <td><strong className="money-text">{money(stay.totalPrice)}</strong><span className="subline">Phí đổi: {money(stay.totalFee)} · {stay.rescheduleCount}/2 lần</span>{stay.status === "COMPLETED" && <span className="subline paid">Thực thu: {money(stay.finalAmount)}</span>}</td>
      <td><span className={`status-badge ${stay.status.toLowerCase()}`} title={stay.status}><i />{statusLabel[stay.status]}</span></td>
      <td className="actions-column"><div className="row-actions"><button type="button" onClick={() => onAction("history", stay)} aria-label={`Lịch sử đơn ${stay.id}`}>Lịch sử</button>
        <button type="button" onClick={() => onAction("reschedule", stay)} disabled={stay.status !== "BOOKED" || stay.rescheduleCount >= 2} title={stay.status !== "BOOKED" ? "Đơn đã kết thúc" : stay.rescheduleCount >= 2 ? "Đã đạt giới hạn 2 lần đổi" : "Đổi ngày nhận chuồng"} aria-label={`Đổi lịch đơn ${stay.id}`}>Đổi lịch</button>
        <button type="button" className="action-complete" disabled={stay.status !== "BOOKED"} onClick={() => onAction("complete", stay)} aria-label={`Hoàn tất đơn ${stay.id}`}>Hoàn tất</button>
        <button type="button" className="action-cancel" disabled={stay.status !== "BOOKED"} onClick={() => onAction("cancel", stay)} aria-label={`Huỷ đơn ${stay.id}`}>Huỷ</button>
      </div></td>
    </tr>)}</tbody>
  </table></div>;
}
