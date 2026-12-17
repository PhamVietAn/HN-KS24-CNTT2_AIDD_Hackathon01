import { useEffect, useRef, useState } from "react";
import { api } from "../api";
import { changeFee, formatDate, money, noticeDays, statusLabel } from "../format";
const titles = { history: "Lịch sử đổi lịch", reschedule: "Đổi ngày nhận chuồng", complete: "Hoàn tất & thanh toán", cancel: "Huỷ đơn lưu trú" };

export default function StayDialog({ mode, stay, today, onClose, onSuccess }) {
  const dialogRef = useRef(null);
  const [newDate, setNewDate] = useState("");
  const [code, setCode] = useState("");
  const [history, setHistory] = useState(null);
  const [historyError, setHistoryError] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  useEffect(() => { const dialog = dialogRef.current; dialog.showModal(); return () => dialog.close(); }, []);
  useEffect(() => {
    if (mode !== "history" && mode !== "reschedule") return;
    const controller = new AbortController();
    api.history(stay.id, controller.signal).then(setHistory).catch((failure) => { if (failure.name !== "AbortError") setHistoryError(failure.message); });
    return () => controller.abort();
  }, [mode, stay.id]);

  async function submit(event) {
    event.preventDefault(); setBusy(true); setError("");
    try {
      const result = mode === "reschedule" ? await api.reschedule(stay.id, newDate) : mode === "complete" ? await api.complete(stay.id, code) : await api.cancel(stay.id);
      onSuccess(result, mode);
    } catch (failure) { setError(failure.message); setBusy(false); }
  }
  const days = today ? noticeDays(today, stay.checkInDate) : null;
  const fee = today ? changeFee(stay, today) : 0;
  const discount = code.trim() === "PAW10" && stay.nights >= 2 ? Math.min(Math.round(stay.totalPrice * 0.1), 100000) : 0;
  const total = stay.totalPrice + stay.totalFee - discount;
  const expired = mode === "reschedule" && days < 0;

  return <dialog ref={dialogRef} className="stay-dialog" aria-labelledby="operation-title" onCancel={(event) => { event.preventDefault(); if (!busy) onClose(); }}>
    <div className="dialog-header"><div><p className="eyebrow">ĐƠN #{stay.id} · {stay.petName}</p><h2 id="operation-title">{titles[mode]}</h2></div><button className="icon-button" type="button" aria-label="Đóng hộp thoại" disabled={busy} onClick={onClose}>×</button></div>
    <div className="stay-summary"><strong>{stay.petName}</strong><span>{stay.ownerName}</span><span>{stay.kennelType} · {stay.nights} đêm · {formatDate(stay.checkInDate)}</span><span>{statusLabel[stay.status]} · Đã đổi {stay.rescheduleCount}/2 lần</span></div>
    <form onSubmit={submit}>
      {mode === "reschedule" && <><label>Ngày nhận chuồng mới<input autoFocus type="date" value={newDate} onChange={(event) => setNewDate(event.target.value)} min={today || undefined} required disabled={busy} /></label><div className="fee-preview"><span>Phí đổi lịch lần này<strong>{money(fee)}</strong></span><p>Báo trước {days} ngày so với ngày nhận chuồng hiện tại. {days >= 3 ? "Miễn phí khi báo trước từ 3 ngày." : days >= 1 ? "Áp dụng 15% tiền lưu trú." : "Áp dụng 30% tiền lưu trú khi đổi trong ngày."}</p></div>{expired && <p className="inline-error" role="alert">Đơn đã quá ngày nhận chuồng, không thể đổi lịch.</p>}</>}
      {mode === "complete" && <><label>Mã ưu đãi <span className="optional">(không bắt buộc)</span><input autoFocus value={code} onChange={(event) => setCode(event.target.value)} placeholder="Ví dụ: PAW10" maxLength={100} disabled={busy} /></label><p className="field-help">PAW10: giảm 10% tiền lưu trú cho đơn từ 2 đêm, tối đa 100.000₫.</p><dl className="receipt"><div><dt>Tiền lưu trú</dt><dd>{money(stay.totalPrice)}</dd></div><div><dt>Phí đổi lịch cộng dồn</dt><dd>{money(stay.totalFee)}</dd></div><div><dt>Giảm giá dự kiến</dt><dd>−{money(discount)}</dd></div><div className="receipt-total"><dt>Tổng thanh toán dự kiến</dt><dd>{money(total)}</dd></div></dl></>}
      {mode === "cancel" && <p className="cancel-message">Xác nhận huỷ lịch lưu trú của <strong>{stay.petName}</strong>? Đơn sẽ chuyển sang trạng thái đã huỷ và vẫn được lưu để tra cứu.</p>}
      {(mode === "history" || mode === "reschedule") && <section className="history-section" aria-label="Các lần đổi lịch"><h3>Lịch sử đổi lịch <span className="count">{history?.length ?? "…"}</span></h3>
        {historyError ? <p className="inline-error" role="alert">{historyError}</p> : !history ? <p className="muted">Đang tải lịch sử…</p> : history.length === 0 ? <p className="history-empty">Đơn này chưa đổi lịch lần nào.</p> : <ol className="history-list">{history.map((entry, index) => <li key={entry.id}><span className="history-number">{index + 1}</span><div><strong>{formatDate(entry.oldDate)} → {formatDate(entry.newDate)}</strong><p>Báo trước {entry.daysBefore} ngày · Phí {money(entry.fee)}</p><small>Thực hiện ngày {formatDate(entry.performedOn)}</small></div></li>)}</ol>}
        {mode === "history" && <p className="history-total">Tổng phí đổi lịch <strong>{money(stay.totalFee)}</strong></p>}
      </section>}
      {error && <p role="alert" className="inline-error">{error}</p>}
      <div className="dialog-footer"><button type="button" className="button secondary" disabled={busy} onClick={onClose}>{mode === "history" ? "Đóng" : "Quay lại"}</button>{mode !== "history" && <button type="submit" className={`button ${mode === "cancel" ? "danger" : "primary"}`} disabled={busy || expired || (mode === "reschedule" && !today)}>{busy ? "Đang xử lý…" : mode === "reschedule" ? "Xác nhận đổi lịch" : mode === "complete" ? "Xác nhận hoàn tất" : "Xác nhận huỷ đơn"}</button>}</div>
    </form>
  </dialog>;
}
