INSERT INTO product (name, price, stock, description, category, status, deleted, create_time, update_time) VALUES
('iPhone 15 Pro', 8999.00, 100, '苹果旗舰手机', '手机', 1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('MacBook Pro 14', 14999.00, 50, '苹果笔记本电脑', '电脑', 1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('AirPods Pro', 1899.00, 200, '苹果无线耳机', '配件', 1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('iPad Pro', 7999.00, 80, '苹果平板', '平板', 1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO order_info (order_no, user_id, total_amount, status, remark, deleted, create_time, update_time) VALUES
('ORD20240101001', 1, 10898.00, 1, '测试订单1', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('ORD20240101002', 2, 14999.00, 0, '测试订单2', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO order_item (order_id, product_id, product_name, price, quantity, sub_total, deleted, create_time, update_time) VALUES
(1, 1, 'iPhone 15 Pro', 8999.00, 1, 8999.00, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(1, 3, 'AirPods Pro', 1899.00, 1, 1899.00, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 2, 'MacBook Pro 14', 14999.00, 1, 14999.00, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);