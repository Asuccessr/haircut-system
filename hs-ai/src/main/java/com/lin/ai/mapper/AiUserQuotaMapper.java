package com.lin.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.ai.domain.po.AiUserQuota;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface AiUserQuotaMapper extends BaseMapper<AiUserQuota> {

    @Select("""
            select * from ai_user_quota
            where user_id = #{userId} and quota_month = #{quotaMonth}
            limit 1
            """)
    AiUserQuota selectByUserAndMonth(@Param("userId") Long userId, @Param("quotaMonth") String quotaMonth);

    @Update("""
            update ai_user_quota
            set chat_used = chat_used + 1,
                updated_at = now()
            where user_id = #{userId}
              and quota_month = #{quotaMonth}
              and chat_used < chat_limit
            """)
    int incrementChatUsedIfAvailable(@Param("userId") Long userId, @Param("quotaMonth") String quotaMonth);
}
