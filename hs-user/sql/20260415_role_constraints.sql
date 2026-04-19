-- 说明：
-- 1. 当前项目未接入 Flyway / Liquibase，此脚本需要手工执行。
-- 2. 执行前请先确认 sys_role.role_code、merchant.user_id、sys_user_role(user_id, role_id) 没有重复数据。

CREATE UNIQUE INDEX uk_sys_role_role_code ON sys_role (role_code);
CREATE UNIQUE INDEX uk_merchant_user_id ON merchant (user_id);
CREATE UNIQUE INDEX uk_sys_user_role_user_role ON sys_user_role (user_id, role_id);
