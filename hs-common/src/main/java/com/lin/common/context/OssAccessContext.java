package com.lin.common.context;

public interface OssAccessContext {

    Long currentUserId();

    Long currentMerchantId();

    boolean currentUserIsAdmin();
}
