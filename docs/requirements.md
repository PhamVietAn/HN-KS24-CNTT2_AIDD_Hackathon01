# PawCare requirements and design

Source: AIDD_Hackathon01_Exam01.docx, read before source changes. The user approved implementation after the read-only analysis on 2026-12-17.

## Approach

Keep the supplied Spring Boot 3 / Java 17 / JPA / MySQL 8 backend and React 18 / Vite frontend. Use controller request/response records, a transactional service, repositories, and centralized JSON errors. A database singleton lock serializes booking writes so capacity, status transitions and reschedule limits remain correct under concurrent requests. It trades write throughput for simple correctness at this small clinic.

An in-memory backend would not meet persistence requirements; replacing the stack would increase scope without satisfying additional criteria. Use the existing UI as a starting point and add accessible dialogs for changes, completion and history.

## Rules and edge cases

- TODAY is PAWCARE_TODAY with default 2026-12-20, independently of wall-clock date.
- GET stays: ascending ID; petName trimmed, case-insensitive literal substring; optional status is exactly BOOKED/CANCELLED/COMPLETED. Missing/empty means no status filter; whitespace-only or any other invalid value -> 400.
- Create: trimmed nonblank names up to SQL limit 100; exact SMALL/LARGE; strict calendar date on/after TODAY; integer nights 1..30. SMALL 200000/night, LARGE 250000/night. Ignore client attempts to supply calculated fields. Return 201 BOOKED.
- Capacity: at most 4 BOOKED stays per check-in date and type, including simultaneous requests. The interpretation follows sample-agent.diff's date counting and the report's check-in-date grouping: nights affect price, not multi-night occupancy.
- Cancel: BOOKED -> CANCELLED, retaining the row; missing ID -> 404, other statuses -> 409.
- Reschedule: BOOKED only; new strict date differs from old date and is on/after TODAY; maximum 2 successful changes. A past old check-in date -> 409. Days notice = DAYS(TODAY, oldDate); >=3 fee 0, 1..2 fee 15%, 0 fee 30%, nearest integer VND. Accumulate totalFee without changing totalPrice/nights. Save old/new date, daysBefore, fee, performedOn=TODAY and increment count atomically. Return stay, fee and complete ordered history. Rejected attempts change nothing.
- Complete: BOOKED only; omitted/blank loyaltyCode means discount 0; trimmed exact PAW10 requires nights>=2 and gives min(round(totalPrice*10%),100000). Invalid code -> 400. finalAmount=totalPrice+totalFee-discount; persist COMPLETED, discount and finalAmount. No further cancellation/rescheduling/completion.
- Report: required strict date; separate SMALL/LARGE BOOKED used/available/total=4. COMPLETED stays whose checkInDate equals report date supply completedCount, baseRevenue, totalFees, totalDiscount, netRevenue. Empty report is zeros. No restriction that report date be future.
- Missing/malformed body, impossible dates, fractional nights and wrong enum inputs -> 400 with an error string. Business state/capacity conflicts -> 409; missing stay -> 404. State lookup precedes semantic checks for mutations on existing IDs.
- Seed #5 is already completed: discount=0, totalFee=0, finalAmount=500000. Preserve all nine seed identities and values.

## API contract

| Method | Path | Input | Success |
|---|---|---|---|
| GET | /api/health | none | {ok,today} |
| GET | /api/stays | petName?, status? | Stay[] |
| POST | /api/stays | {petName,ownerName,kennelType,checkInDate,nights} | 201 Stay |
| POST | /api/stays/{id}/cancel | none | Stay |
| POST | /api/stays/{id}/reschedule | {newDate} | {stay,fee,history} |
| GET | /api/stays/{id}/history | none | History[] |
| POST | /api/stays/{id}/complete | {loyaltyCode?} or no body | Stay |
| GET | /api/reports/daily | date | {date,capacity:{SMALL,LARGE},completedCount,baseRevenue,totalFees,totalDiscount,netRevenue} |

Stay fields: id, petName, ownerName, kennelType, checkInDate, nights, totalPrice, status, rescheduleCount, totalFee, discount, finalAmount (null until completed).
History fields: id, stayId, oldDate, newDate, daysBefore, fee, performedOn. Errors: {error:string}.

## Scope

No login, pet medical records, online payments, checkout-date constraints, hard deletion, nightly interval occupancy or changes to sample-agent.diff. Do not reset an existing database without an explicit user request. The verification database is isolated from existing local applications.
