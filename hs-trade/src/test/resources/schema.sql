drop table if exists trade_order_log;
drop table if exists trade_refund_record;
drop table if exists trade_payment_record;
drop table if exists trade_order_item;
drop table if exists trade_order;

create table trade_order (
    id bigint auto_increment primary key,
    order_no varchar(64) not null,
    user_id bigint not null,
    merchant_id bigint not null,
    appointment_id bigint not null,
    total_amount decimal(10, 2) not null,
    discount_amount decimal(10, 2) not null,
    payable_amount decimal(10, 2) not null,
    paid_amount decimal(10, 2) not null,
    status varchar(32) not null,
    coupon_id bigint,
    pay_deadline timestamp,
    user_remark varchar(255),
    cancelled_reason varchar(255),
    cancelled_by varchar(32),
    completed_time timestamp,
    closed_time timestamp,
    deleted int not null,
    created_at timestamp,
    updated_at timestamp
);

create unique index uk_trade_order_appointment_id on trade_order(appointment_id);

create table trade_order_item (
    id bigint auto_increment primary key,
    order_id bigint not null,
    service_id bigint not null,
    service_name varchar(100) not null,
    cover_url varchar(255),
    category_id bigint,
    price decimal(10, 2) not null,
    duration int,
    quantity int,
    support_home_service int,
    appointment_date date,
    start_time timestamp,
    end_time timestamp,
    created_at timestamp
);

create table trade_payment_record (
    id bigint auto_increment primary key,
    order_id bigint not null,
    order_no varchar(64) not null,
    pay_no varchar(64) not null,
    pay_channel varchar(32) not null,
    pay_status varchar(32) not null,
    pay_amount decimal(10, 2) not null,
    third_party_trade_no varchar(128),
    client_ip varchar(64),
    pay_time timestamp,
    notify_time timestamp,
    notify_content varchar(1000),
    fail_reason varchar(255),
    created_at timestamp,
    updated_at timestamp
);

create table trade_refund_record (
    id bigint auto_increment primary key,
    order_id bigint not null,
    order_no varchar(64) not null,
    refund_no varchar(64) not null,
    refund_amount decimal(10, 2) not null,
    refund_status varchar(32) not null,
    refund_reason varchar(255),
    third_party_refund_no varchar(128),
    apply_by varchar(32),
    refund_time timestamp,
    fail_reason varchar(255),
    created_at timestamp,
    updated_at timestamp
);

create table trade_order_log (
    id bigint auto_increment primary key,
    order_id bigint not null,
    order_no varchar(64) not null,
    operator_id bigint,
    operator_type varchar(32),
    action varchar(32),
    before_status varchar(32),
    after_status varchar(32),
    remark varchar(255),
    created_at timestamp
);
