# PawCare agent rules

- Never open, print, stage or commit `.env`. Use process environment variables for database configuration. Never put credentials in evidence.
- Preserve `sample-agent.diff` byte-for-byte. Critique it only in `submission.md`.
- Keep `PAWCARE_TODAY` default `2026-12-20`; inject it into every date-dependent business rule. Never substitute the computer date.
- Backend owns validation, capacity, prices, fees, discounts and status transitions. UI validation is supplementary.
- Date inputs must match `YYYY-MM-DD` and parse strictly. Nights must be an integer from 1 through 30. Names trim to 1 through 100 characters.
- Capacity means BOOKED stays with the same check-in date AND kennel type, with four places per type. Do not count overlapping nights.
- All booking mutations take the database booking lock inside one transaction before reading stays; rescheduling updates the stay and inserts history atomically.
- Return JSON `{ "error": "..." }` for rejected requests: validation 400, missing stay 404, business conflict 409.
- Use integer VND. Fees use TODAY to OLD check-in date. PAW10 applies only to base price, at least two nights, capped at 100000.
- Write and run business/API regression tests. Record actual inputs, HTTP statuses and results; never invent evidence.
- Before a progress commit, inspect `git diff --stat` and run checks relevant to the change. Finish with backend tests, React build, browser verification and clean Git status.
- Keep `.env`, generated builds, Gradle caches and node_modules out of Git. Use descriptive English identifiers. Authentication, payment gateways and nightly occupancy are outside this exam.
