-- Chạy trên MySQL của module mới; không trên SQLite.
SELECT 'orders' AS table_name, COUNT(*) AS row_count FROM nb_order
UNION ALL SELECT 'details', COUNT(*) FROM nb_order_detail
UNION ALL SELECT 'beneficiaries', COUNT(*) FROM nb_beneficiary
UNION ALL SELECT 'audits', COUNT(*) FROM nb_order_audit;

SELECT id,application_number,quote_id,created_by,status,payment_status,annual_premium,installment_premium,submitted_at
FROM nb_order ORDER BY id DESC;
SELECT order_id,product_code,product_name,quantity,sum_assured,annual_premium,installment_premium,tariff_version
FROM nb_order_detail ORDER BY id DESC;
SELECT order_id,full_name,relationship,percentage FROM nb_beneficiary ORDER BY id DESC;
SELECT order_id,actor,event,occurred_at FROM nb_order_audit ORDER BY id DESC;
-- Kiểm tra khóa ngoại / engine giao dịch:
SELECT table_name,engine FROM information_schema.tables
WHERE table_schema=DATABASE() AND table_name LIKE 'nb_%';
