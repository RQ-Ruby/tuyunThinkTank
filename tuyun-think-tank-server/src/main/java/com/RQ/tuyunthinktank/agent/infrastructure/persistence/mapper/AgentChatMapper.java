package com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper;

import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface AgentChatMapper extends BaseMapper<AgentChat> {

    @Select("SELECT * FROM agent_chat WHERE id = #{id} AND isDelete = 0 FOR UPDATE")
    AgentChat selectForUpdate(@Param("id") Long id);
}