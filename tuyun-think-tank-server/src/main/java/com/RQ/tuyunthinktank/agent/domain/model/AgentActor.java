package com.RQ.tuyunthinktank.agent.domain.model;

import com.RQ.tuyunthinktank.model.entity.User;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AgentActor {
    private User user;
    private Long userId;
    private boolean admin;
}
