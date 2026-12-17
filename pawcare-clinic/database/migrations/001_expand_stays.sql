-- Run ONCE against an existing ORIGINAL starter database instead of init.sql.
-- Preserves all stays. init.sql already includes this schema for new databases.
USE pawcare_db;
ALTER TABLE stays
  ADD COLUMN reschedule_count INT NOT NULL DEFAULT 0,
  ADD COLUMN total_fee INT NOT NULL DEFAULT 0,
  ADD COLUMN discount INT NOT NULL DEFAULT 0,
  ADD COLUMN final_amount INT NULL,
  ADD INDEX idx_stays_capacity (check_in_date, kennel_type, status);
UPDATE stays SET final_amount = total_price WHERE status = 'COMPLETED';
CREATE TABLE booking_lock (id BIGINT PRIMARY KEY);
INSERT INTO booking_lock (id) VALUES (1);
CREATE TABLE reschedule_logs (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  stay_id BIGINT NOT NULL,
  old_date DATE NOT NULL,
  new_date DATE NOT NULL,
  days_before BIGINT NOT NULL,
  fee INT NOT NULL,
  performed_on DATE NOT NULL,
  CONSTRAINT fk_reschedule_stay FOREIGN KEY (stay_id) REFERENCES stays(id),
  INDEX idx_reschedule_history (stay_id, id)
);
