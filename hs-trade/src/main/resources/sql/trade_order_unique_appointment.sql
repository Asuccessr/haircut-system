-- 为交易订单增加预约唯一索引，作为“一个预约只生成一个订单”的最终防线。
alter table trade_order
    add unique index uk_trade_order_appointment_id (appointment_id);
