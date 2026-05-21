package com.lin.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.ai.domain.po.AiChatMessage;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AiChatMessageMapper extends BaseMapper<AiChatMessage> {
}
