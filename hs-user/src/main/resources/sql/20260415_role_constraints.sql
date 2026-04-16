-- 说明：
-- 1. 当前项目没有接入 Flyway / Liquibase，这个脚本需要手工执行。
-- 2. 执行前请先确认 sys_role.role_code 和 sys_user_role(user_id, role_id) 没有重复数据。

-- 角色主表只保存角色定义，避免并发初始化默认 USER 角色时出现重复记录
CREATE UNIQUE INDEX uk_sys_role_role_code ON sys_role (role_code);

-- 用户角色关联表保证同一用户和同一角色只绑定一次
CREATE UNIQUE INDEX uk_sys_user_role_user_role ON sys_user_role (user_id, role_id);
