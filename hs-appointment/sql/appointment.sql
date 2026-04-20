CREATE TABLE merchant_schedule_rule (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '排班规则ID',
    merchant_id BIGINT NOT NULL COMMENT '商家ID',
    weekday TINYINT NOT NULL COMMENT '星期 1-7',
    start_time TIME NOT NULL COMMENT '开始时间',
    end_time TIME NOT NULL COMMENT '结束时间',
    unit_minutes INT NOT NULL DEFAULT 30 COMMENT '时间粒度，单位分钟',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态 1启用 0停用',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_schedule_rule_merchant_weekday (merchant_id, weekday, status)
) COMMENT='商家排班规则表';

CREATE TABLE merchant_schedule_exception (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '排班例外ID',
    merchant_id BIGINT NOT NULL COMMENT '商家ID',
    schedule_date DATE NOT NULL COMMENT '特殊日期',
    exception_type VARCHAR(20) NOT NULL COMMENT '例外类型 CLOSED OPEN CUSTOM',
    start_time TIME DEFAULT NULL COMMENT '开始时间',
    end_time TIME DEFAULT NULL COMMENT '结束时间',
    remark VARCHAR(255) DEFAULT NULL COMMENT '备注',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态 1有效 0无效',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_schedule_exception_merchant_date (merchant_id, schedule_date, status)
) COMMENT='商家排班例外表';

CREATE TABLE appointment_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '预约ID',
    appointment_no VARCHAR(50) NOT NULL COMMENT '预约编号',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    merchant_id BIGINT NOT NULL COMMENT '商家ID',
    service_id BIGINT NOT NULL COMMENT '服务ID',
    appointment_date DATE NOT NULL COMMENT '预约日期',
    start_time DATETIME NOT NULL COMMENT '开始时间',
    end_time DATETIME NOT NULL COMMENT '结束时间',
    duration INT NOT NULL COMMENT '服务时长，单位分钟',
    is_home_service TINYINT NOT NULL DEFAULT 0 COMMENT '是否上门 0否 1是',
    address_id BIGINT DEFAULT NULL COMMENT '用户地址ID，上门服务时使用',
    address_snapshot VARCHAR(500) DEFAULT NULL COMMENT '地址快照',
    contact_name VARCHAR(50) DEFAULT NULL COMMENT '联系人',
    contact_phone VARCHAR(20) DEFAULT NULL COMMENT '联系电话',
    user_remark VARCHAR(255) DEFAULT NULL COMMENT '用户备注',
    merchant_remark VARCHAR(255) DEFAULT NULL COMMENT '商家备注',
    status VARCHAR(30) NOT NULL COMMENT '预约状态',
    source VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '预约来源 USER ADMIN SYSTEM',
    cancelled_by VARCHAR(20) DEFAULT NULL COMMENT '取消方 USER MERCHANT ADMIN SYSTEM',
    cancelled_reason VARCHAR(255) DEFAULT NULL COMMENT '取消原因',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    CONSTRAINT uk_appointment_no UNIQUE (appointment_no),
    INDEX idx_appointment_user_created (user_id, created_at),
    INDEX idx_appointment_merchant_date_status (merchant_id, appointment_date, status),
    INDEX idx_appointment_service_id (service_id),
    INDEX idx_appointment_status (status)
) COMMENT='预约记录表';

CREATE TABLE appointment_operation_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '操作日志ID',
    appointment_id BIGINT NOT NULL COMMENT '预约ID',
    operator_id BIGINT DEFAULT NULL COMMENT '操作人ID',
    operator_type VARCHAR(20) NOT NULL COMMENT '操作人类型 USER MERCHANT ADMIN SYSTEM',
    action VARCHAR(30) NOT NULL COMMENT '操作动作 CREATE CONFIRM REJECT CANCEL RESCHEDULE COMPLETE NO_SHOW',
    before_status VARCHAR(30) DEFAULT NULL COMMENT '操作前状态',
    after_status VARCHAR(30) DEFAULT NULL COMMENT '操作后状态',
    remark VARCHAR(255) DEFAULT NULL COMMENT '备注',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_appointment_log_appointment_id (appointment_id)
) COMMENT='预约操作日志表';
