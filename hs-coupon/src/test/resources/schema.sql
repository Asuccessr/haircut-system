drop table if exists coupon_operation_log;
drop table if exists user_coupon;
drop table if exists coupon_template;

create table coupon_template (
    id bigint auto_increment primary key,
    merchant_id bigint not null,
    title varchar(100) not null,
    coupon_type int not null,
    threshold_amount decimal(10, 2),
    discount_amount decimal(10, 2),
    discount_rate decimal(10, 2),
    total_stock int,
    issued_stock int,
    used_stock int,
    receive_limit_per_user int,
    issue_mode varchar(16),
    valid_type int,
    start_time timestamp,
    end_time timestamp,
    valid_days int,
    issue_start_time timestamp,
    issue_end_time timestamp,
    status int,
    deleted int,
    created_by bigint,
    updated_by bigint,
    created_at timestamp,
    updated_at timestamp
);

create table user_coupon (
    id bigint auto_increment primary key,
    user_id bigint not null,
    template_id bigint not null,
    merchant_id bigint not null,
    title varchar(100) not null,
    coupon_type int not null,
    threshold_amount decimal(10, 2),
    discount_amount decimal(10, 2),
    discount_rate decimal(10, 2),
    valid_start_time timestamp,
    valid_end_time timestamp,
    status int not null,
    order_no varchar(64),
    locked_at timestamp,
    used_at timestamp,
    expired_at timestamp,
    source varchar(32),
    version int,
    created_at timestamp,
    updated_at timestamp
);

create table coupon_operation_log (
    id bigint auto_increment primary key,
    user_coupon_id bigint,
    template_id bigint,
    user_id bigint,
    order_no varchar(64),
    operation_type varchar(32),
    before_status int,
    after_status int,
    operator_type varchar(32),
    operator_id bigint,
    remark varchar(255),
    created_at timestamp
);
