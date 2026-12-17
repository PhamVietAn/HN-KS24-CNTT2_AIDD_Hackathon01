export const money = (value) => new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND", maximumFractionDigits: 0 }).format(value ?? 0);
export const formatDate = (value) => value ? value.split("-").reverse().join("/") : "—";
export const statusLabel = { BOOKED: "Đã đặt", CANCELLED: "Đã huỷ", COMPLETED: "Hoàn tất" };
export function noticeDays(today, checkInDate) {
  return Math.round((Date.parse(`${checkInDate}T00:00:00Z`) - Date.parse(`${today}T00:00:00Z`)) / 86400000);
}
export function changeFee(stay, today) {
  const days = noticeDays(today, stay.checkInDate);
  return Math.round(stay.totalPrice * (days >= 3 ? 0 : days >= 1 ? 0.15 : 0.3));
}
