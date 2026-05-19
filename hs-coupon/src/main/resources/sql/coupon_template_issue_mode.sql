-- 为优惠券模板增加发放模式字段，NORMAL 表示普通发放，SECKILL 表示秒杀发放。
alter table coupon_template
    add column issue_mode varchar(16) not null default 'NORMAL' comment '发放模式 NORMAL普通发放 SECKILL秒杀发放';
