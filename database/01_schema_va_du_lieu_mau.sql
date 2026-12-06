-- Standalone MySQL/InnoDB transaction boundary for the new module. Legacy SQLite is untouched.
CREATE TABLE IF NOT EXISTS nb_product (
 code VARCHAR(40) PRIMARY KEY, name VARCHAR(160) NOT NULL, kind VARCHAR(12) NOT NULL,
 required_main_code VARCHAR(40), active BOOLEAN NOT NULL,
 min_sum_assured DECIMAL(19,2) NOT NULL, max_sum_assured DECIMAL(19,2) NOT NULL,
 rate_per_thousand DECIMAL(10,6) NOT NULL, min_age INT NOT NULL, max_age INT NOT NULL,
 max_maturity_age INT NOT NULL, tariff_version VARCHAR(40) NOT NULL
);
CREATE TABLE IF NOT EXISTS nb_order (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 quote_id VARCHAR(36) NOT NULL UNIQUE, application_number VARCHAR(48) NOT NULL UNIQUE,
 created_by VARCHAR(100) NOT NULL, submitted_at TIMESTAMP(6) NOT NULL,
 status VARCHAR(40) NOT NULL, payment_status VARCHAR(40) NOT NULL,
 full_name VARCHAR(160) NOT NULL, date_of_birth DATE NOT NULL, phone VARCHAR(20) NOT NULL,
 occupation VARCHAR(160) NOT NULL, annual_income DECIMAL(19,2) NOT NULL,
 coverage_years INT NOT NULL, payment_years INT NOT NULL, frequency VARCHAR(24) NOT NULL,
 health_answer VARCHAR(3) NOT NULL, health_details VARCHAR(2000) NOT NULL,
 annual_premium DECIMAL(19,2) NOT NULL, installment_premium DECIMAL(19,2) NOT NULL,
 truthful_declaration BOOLEAN NOT NULL, terms_acknowledged BOOLEAN NOT NULL,
 data_consent BOOLEAN NOT NULL, consent_version VARCHAR(40) NOT NULL
);
CREATE TABLE IF NOT EXISTS nb_order_detail (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, order_id BIGINT NOT NULL, product_code VARCHAR(40) NOT NULL,
 product_name VARCHAR(160) NOT NULL, kind VARCHAR(12) NOT NULL, quantity INT NOT NULL CHECK(quantity=1),
 sum_assured DECIMAL(19,2) NOT NULL, annual_premium DECIMAL(19,2) NOT NULL,
 installment_premium DECIMAL(19,2) NOT NULL, tariff_version VARCHAR(40) NOT NULL,
 FOREIGN KEY(order_id) REFERENCES nb_order(id), FOREIGN KEY(product_code) REFERENCES nb_product(code),
 UNIQUE(order_id,product_code)
);
CREATE TABLE IF NOT EXISTS nb_beneficiary (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, order_id BIGINT NOT NULL,
 full_name VARCHAR(160) NOT NULL, date_of_birth DATE NOT NULL, relationship VARCHAR(80) NOT NULL,
 percentage DECIMAL(5,2) NOT NULL CHECK(percentage>0 AND percentage<=100),
 FOREIGN KEY(order_id) REFERENCES nb_order(id)
);
CREATE TABLE IF NOT EXISTS nb_order_audit (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, order_id BIGINT NOT NULL, actor VARCHAR(100) NOT NULL,
 event VARCHAR(40) NOT NULL, occurred_at TIMESTAMP(6) NOT NULL,
 FOREIGN KEY(order_id) REFERENCES nb_order(id)
);
-- Synthetic teaching products; not an insurer tariff or an offer of insurance.
INSERT INTO nb_product (code,name,kind,required_main_code,active,min_sum_assured,max_sum_assured,rate_per_thousand,min_age,max_age,max_maturity_age,tariff_version)
 SELECT 'DEMO-LIFE','Bảo vệ sinh mạng – minh họa','MAIN',NULL,TRUE,100000000,2000000000,12,18,60,75,'DEMO-V1'
 WHERE NOT EXISTS (SELECT 1 FROM nb_product WHERE code='DEMO-LIFE');
INSERT INTO nb_product (code,name,kind,required_main_code,active,min_sum_assured,max_sum_assured,rate_per_thousand,min_age,max_age,max_maturity_age,tariff_version)
 SELECT 'DEMO-ACCIDENT','Bổ trợ tai nạn – minh họa','RIDER','DEMO-LIFE',TRUE,50000000,1000000000,2,18,60,65,'DEMO-V1'
 WHERE NOT EXISTS (SELECT 1 FROM nb_product WHERE code='DEMO-ACCIDENT');
