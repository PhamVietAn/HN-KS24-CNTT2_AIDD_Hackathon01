DROP TABLE IF EXISTS reschedule_logs;
DROP TABLE IF EXISTS stays;
DROP TABLE IF EXISTS booking_lock;
CREATE TABLE booking_lock (id BIGINT PRIMARY KEY);
INSERT INTO booking_lock VALUES (1);
CREATE TABLE stays (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 pet_name VARCHAR(100) NOT NULL,
 owner_name VARCHAR(100) NOT NULL,
 kennel_type VARCHAR(10) NOT NULL,
 check_in_date DATE NOT NULL,
 nights INT NOT NULL,
 total_price INT NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'BOOKED',
 reschedule_count INT NOT NULL DEFAULT 0,
 total_fee INT NOT NULL DEFAULT 0,
 discount INT NOT NULL DEFAULT 0,
 final_amount INT
);
CREATE TABLE reschedule_logs (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 stay_id BIGINT NOT NULL,
 old_date DATE NOT NULL,
 new_date DATE NOT NULL,
 days_before BIGINT NOT NULL,
 fee INT NOT NULL,
 performed_on DATE NOT NULL,
 FOREIGN KEY (stay_id) REFERENCES stays(id)
);
INSERT INTO stays (pet_name,owner_name,kennel_type,check_in_date,nights,total_price,status,final_amount) VALUES
 ('Milo','Nguyen Minh Anh','SMALL','2026-12-25',2,400000,'BOOKED',NULL),
 ('Bong','Tran Quoc Bao','SMALL','2026-12-22',3,600000,'BOOKED',NULL),
 ('Lucky','Le Thu Ha','LARGE','2026-12-20',2,500000,'BOOKED',NULL),
 ('Kiki','Pham Gia Huy','SMALL','2026-12-28',1,200000,'CANCELLED',NULL),
 ('Max','Do Hai Nam','LARGE','2026-12-15',2,500000,'COMPLETED',500000),
 ('Su','Vo Lan Chi','SMALL','2026-12-26',1,200000,'BOOKED',NULL),
 ('Bi','Hoang Duc Anh','SMALL','2026-12-26',1,200000,'BOOKED',NULL),
 ('Na','Bui Thanh Mai','SMALL','2026-12-26',1,200000,'BOOKED',NULL),
 ('Xoai','Dang Quang Vinh','SMALL','2026-12-26',1,200000,'BOOKED',NULL);
