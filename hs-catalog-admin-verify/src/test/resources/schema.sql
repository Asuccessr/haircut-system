drop table if exists service_media;
drop table if exists service_tag;
drop table if exists service_info;
drop table if exists service_category;

create table service_category (
    id bigint auto_increment primary key,
    name varchar(100),
    icon varchar(255),
    sort int,
    status int,
    created_at timestamp,
    updated_at timestamp
);

create table service_info (
    id bigint auto_increment primary key,
    merchant_id bigint not null,
    category_id bigint not null,
    service_name varchar(100) not null,
    cover_url varchar(255),
    description varchar(2000),
    price decimal(10, 2),
    duration int,
    support_home_service int,
    audit_status varchar(32),
    publish_status varchar(32),
    audit_remark varchar(255),
    sales_count int,
    deleted int,
    created_by bigint,
    updated_by bigint,
    created_at timestamp,
    updated_at timestamp
);

create table service_tag (
    id bigint auto_increment primary key,
    service_id bigint not null,
    tag_name varchar(100),
    created_at timestamp
);

create table service_media (
    id bigint auto_increment primary key,
    service_id bigint not null,
    media_url varchar(255),
    sort int,
    created_at timestamp
);
