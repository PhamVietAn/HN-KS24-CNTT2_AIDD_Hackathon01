import { useState } from "react";
import { money } from "../format";
const initial = { petName: "", ownerName: "", kennelType: "SMALL", checkInDate: "2026-12-24", nights: 2 };

export default function BookingForm({ today, onCreate }) {
  const [form, setForm] = useState(initial);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const update = (field) => (event) => setForm({ ...form, [field]: event.target.value });
  async function submit(event) {
    event.preventDefault(); setBusy(true); setError("");
    try { await onCreate(form); setForm((current) => ({ ...current, petName: "", ownerName: "" })); }
    catch (failure) { setError(failure.message); }
    finally { setBusy(false); }
  }
  const estimate = Number(form.nights) * (form.kennelType === "SMALL" ? 200000 : 250000);
  return <section className="card booking-card" aria-labelledby="booking-heading">
    <div className="section-heading"><div><p className="eyebrow">CHÀO ĐÓN THÀNH VIÊN NHỎ</p><h2 id="booking-heading">Tạo đơn lưu trú</h2></div><span className="round-icon" aria-hidden="true">＋</span></div>
    <form onSubmit={submit}><fieldset disabled={busy || !today}>
      <label>Tên thú cưng<input name="petName" value={form.petName} onChange={update("petName")} placeholder="Ví dụ: Milo" required maxLength={100} /></label>
      <label>Tên chủ nuôi<input name="ownerName" value={form.ownerName} onChange={update("ownerName")} placeholder="Họ và tên chủ nuôi" required maxLength={100} /></label>
      <label>Loại chuồng<select name="kennelType" value={form.kennelType} onChange={update("kennelType")}><option value="SMALL">SMALL · 200.000₫ / đêm</option><option value="LARGE">LARGE · 250.000₫ / đêm</option></select></label>
      <div className="two-columns"><label>Ngày nhận chuồng<input name="checkInDate" type="date" value={form.checkInDate} onChange={update("checkInDate")} min={today || undefined} required /></label><label>Số đêm<input name="nights" type="number" min="1" max="30" step="1" value={form.nights} onChange={update("nights")} required /></label></div>
      <div className="price-estimate"><span>Tổng tiền dự kiến<small>Chưa bao gồm phí đổi lịch</small></span><strong>{money(Number.isFinite(estimate) ? estimate : 0)}</strong></div>
      {error && <p role="alert" className="inline-error">{error}</p>}
      <button type="submit" className="button primary full-width">{busy ? "Đang đặt lịch…" : "＋ Đặt lịch lưu trú"}</button>
    </fieldset></form>
  </section>;
}
