ALTER TABLE merchant
    ADD COLUMN allow_platform_coupons TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否允许使用平台发放的优惠券';

UPDATE merchant
SET allow_platform_coupons = 1
WHERE allow_platform_coupons IS NULL;
