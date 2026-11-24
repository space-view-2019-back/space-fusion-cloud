-- ============================================================
-- ERP 数据爬取所需自定义字典
-- 数据库：PostgreSQL
-- 说明：ERP_CRAWL_CFG 为对象类字典（type=json），requestUrl 必填，baseUrl 为空时使用代码内默认地址
-- ============================================================
-- ERP 爬取配置：requestUrl-请求地址（POST 后返回 ERP 登录态 Cookie），baseUrl-单据列表接口 host
INSERT INTO d_custom_dict (id, name, label, value, type)
VALUES (2026112300000000001, 'ERP爬取配置', 'ERP_CRAWL_CFG',
        '{"requestUrl":"http://127.0.0.1:3010/inner/erp/getRequestHeaders","baseUrl":"https://10.67.232.19"}', 'json')
ON CONFLICT (label) DO UPDATE SET name = EXCLUDED.name, value = EXCLUDED.value, type = EXCLUDED.type;
