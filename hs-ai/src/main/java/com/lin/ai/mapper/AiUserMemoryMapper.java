package com.lin.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.ai.domain.po.AiUserMemory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AiUserMemoryMapper extends BaseMapper<AiUserMemory> {

    @Select("""
            select * from ai_user_memory
            where user_id = #{userId}
            limit 1
            """)
    AiUserMemory selectByUserId(@Param("userId") Long userId);
}
