async function request(path, { body, ...options } = {}) {
  let response;
  try {
    response = await fetch(`/api${path}`, { ...options, ...(body !== undefined ? { headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) } : {}) });
  } catch (error) {
    if (error.name === "AbortError") throw error;
    throw new Error("Không thể kết nối Backend. Vui lòng kiểm tra dịch vụ tại cổng 8080.");
  }
  const data = await response.json().catch(() => null);
  if (!response.ok) throw new Error(data?.error || `Yêu cầu thất bại (HTTP ${response.status}).`);
  return data;
}
export const api = {
  health: (signal) => request("/health", { signal }),
  list: (filters, signal) => request(`/stays?${new URLSearchParams(filters)}`, { signal }),
  create: (body) => request("/stays", { method: "POST", body }),
  history: (id, signal) => request(`/stays/${id}/history`, { signal }),
  cancel: (id) => request(`/stays/${id}/cancel`, { method: "POST" }),
  reschedule: (id, newDate) => request(`/stays/${id}/reschedule`, { method: "POST", body: { newDate } }),
  complete: (id, loyaltyCode) => request(`/stays/${id}/complete`, { method: "POST", body: { loyaltyCode } }),
  report: (date, signal) => request(`/reports/daily?${new URLSearchParams({ date })}`, { signal }),
};
