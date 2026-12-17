import { useEffect, useState } from "react";
import { api } from "./api";
import BookingForm from "./components/BookingForm";
import StayTable from "./components/StayTable";
import StayDialog from "./components/StayDialog";
import DailyReport from "./components/DailyReport";
import { formatDate, money } from "./format";

export default function App() {
  const [today, setToday] = useState(null);
  const [stays, setStays] = useState([]);
  const [filters, setFilters] = useState({ petName: "", status: "" });
  const [draftFilters, setDraftFilters] = useState(filters);
  const [loading, setLoading] = useState(true);
  const [listError, setListError] = useState("");
  const [banner, setBanner] = useState(null);
  const [dialog, setDialog] = useState(null);
  const [revision, setRevision] = useState(0);
  const [reportDate, setReportDate] = useState("2026-12-26");
  const [report, setReport] = useState(null);
  const [reportLoading, setReportLoading] = useState(true);
  const [reportError, setReportError] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    api.health(controller.signal).then((data) => setToday(data.today)).catch((error) => {
      if (error.name !== "AbortError") setBanner({ type: "err", text: error.message });
    });
    return () => controller.abort();
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setListError("");
    api.list(filters, controller.signal).then(setStays).catch((error) => {
      if (error.name !== "AbortError") setListError(error.message);
    }).finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [filters, revision]);

  useEffect(() => {
    const controller = new AbortController();
    setReportLoading(true);
    setReportError("");
    api.report(reportDate, controller.signal).then(setReport).catch((error) => {
      if (error.name !== "AbortError") setReportError(error.message);
    }).finally(() => { if (!controller.signal.aborted) setReportLoading(false); });
    return () => controller.abort();
  }, [reportDate, revision]);

  function refresh(message) {
    setBanner({ type: "ok", text: message });
    setRevision((value) => value + 1);
  }

  async function createBooking(form) {
    const created = await api.create({ ...form, nights: Number(form.nights) });
    refresh(`Đã tạo đơn #${created.id} cho ${created.petName}. Tổng tiền ${money(created.totalPrice)}.`);
  }

  function mutationFinished(result, mode) {
    setDialog(null);
    if (mode === "reschedule") refresh(`Đã đổi lịch đơn #${result.stay.id}. Phí lần này: ${money(result.fee)}.`);
    else if (mode === "complete") refresh(`Đã hoàn tất đơn #${result.id}. Thực thu: ${money(result.finalAmount)}.`);
    else refresh(`Đã huỷ đơn #${result.id}. Thông tin đơn vẫn được lưu lại.`);
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand" href="#" aria-label="PawCare trang chủ"><img className="brand-mark" src="/paw.svg" alt="" /><span>PawCare<small>CLINIC & BOARDING</small></span></a>
        <nav aria-label="Điều hướng chính"><a href="#stays">Lịch lưu trú</a><a href="#report">Báo cáo ngày</a></nav>
        <span className={`connection ${today ? "connected" : ""}`}><i />{today ? "Đã kết nối" : "Đang kết nối"}</span>
      </header>
      <main>
        <section className="page-heading">
          <div><p className="eyebrow">KHÔNG GIAN CHĂM SÓC THÚ CƯNG</p><h1>Quản lý lưu trú</h1><p>Theo dõi lịch hẹn, chăm sóc chu đáo từng kỳ lưu trú.</p></div>
          <div className="system-date"><span>Ngày hệ thống · TODAY</span><strong>{today ? formatDate(today) : "Đang tải…"}</strong><small>Mốc ngày dùng để đặt và đổi lịch</small></div>
        </section>
        {banner && <div className={`banner ${banner.type}`} role={banner.type === "err" ? "alert" : "status"}><span>{banner.text}</span><button type="button" className="icon-button" onClick={() => setBanner(null)} aria-label="Đóng thông báo">×</button></div>}
        <div className="workspace-grid">
          <aside><BookingForm today={today} onCreate={createBooking} /><div className="care-note"><span aria-hidden="true">♡</span><div><strong>Một kỳ lưu trú, trọn an tâm</strong><p>Mỗi loại chuồng có 4 chỗ theo ngày nhận. Bạn có thể đổi lịch tối đa 2 lần cho mỗi đơn.</p></div></div></aside>
          <section className="card stays-card" id="stays" aria-labelledby="stays-heading">
            <div className="section-heading"><div><p className="eyebrow">LỊCH HẸN CỦA CÁC BÉ</p><h2 id="stays-heading">Danh sách lưu trú <span className="count">{stays.length}</span></h2></div><button type="button" className="button ghost" onClick={() => setRevision((value) => value + 1)} disabled={loading}>↻ Làm mới</button></div>
            <form className="filters" onSubmit={(event) => { event.preventDefault(); setFilters({ ...draftFilters }); }}>
              <label className="search-field"><span className="sr-only">Tìm tên thú cưng</span><span aria-hidden="true">⌕</span><input placeholder="Tìm theo tên thú cưng…" value={draftFilters.petName} onChange={(event) => setDraftFilters({ ...draftFilters, petName: event.target.value })} /></label>
              <label><span className="sr-only">Lọc trạng thái</span><select value={draftFilters.status} onChange={(event) => setDraftFilters({ ...draftFilters, status: event.target.value })}><option value="">Tất cả trạng thái</option><option value="BOOKED">Đã đặt</option><option value="CANCELLED">Đã huỷ</option><option value="COMPLETED">Hoàn tất</option></select></label>
              <button className="button secondary" type="submit">Lọc</button>
            </form>
            {listError && <p role="alert" className="inline-error">{listError}</p>}
            <StayTable stays={stays} loading={loading} onAction={(mode, stay) => setDialog({ mode, stay })} />
            <p className="table-footnote">Sắp xếp theo ID tăng dần · Đơn đã huỷ và hoàn tất được giữ lại để tra cứu.</p>
          </section>
        </div>
        <DailyReport date={reportDate} report={report} loading={reportLoading} error={reportError} onDateChange={setReportDate} onRefresh={() => setRevision((value) => value + 1)} />
      </main>
      <footer>PawCare <span>Chăm sóc tận tâm, quản lý nhẹ nhàng.</span><span>SMALL 200.000₫ / đêm · LARGE 250.000₫ / đêm</span></footer>
      {dialog && <StayDialog key={`${dialog.mode}-${dialog.stay.id}`} {...dialog} today={today} onClose={() => setDialog(null)} onSuccess={mutationFinished} />}
    </div>
  );
}
