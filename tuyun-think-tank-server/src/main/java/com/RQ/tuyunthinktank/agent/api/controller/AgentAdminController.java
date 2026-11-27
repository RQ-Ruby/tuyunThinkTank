package com.RQ.tuyunthinktank.agent.api.controller;

import com.RQ.tuyunthinktank.agent.api.vo.AgentToolCallVO;
import com.RQ.tuyunthinktank.agent.api.vo.AgentToolConfigVO;
import com.RQ.tuyunthinktank.agent.application.service.AgentToolRegistry;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentToolCall;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentToolConfig;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentToolCallMapper;
import com.RQ.tuyunthinktank.annotation.AuthCheck;
import com.RQ.tuyunthinktank.common.BaseResponse;
import com.RQ.tuyunthinktank.common.ResultUtils;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/** Agent 工具配置和审计查询。 */
@RestController
@RequestMapping("/agent/admin")
public class AgentAdminController {
    @Resource private AgentToolRegistry registry;
    @Resource private AgentToolCallMapper toolCallMapper;

    @GetMapping("/tools")
    @AuthCheck(mustRole = "admin")
    public BaseResponse<List<AgentToolConfigVO>> tools() {
        List<AgentToolConfigVO> result = new ArrayList<>();
        for (AgentToolConfig item : registry.listConfigs()) {
            result.add(AgentToolConfigVO.builder().toolName(item.getToolName()).displayName(item.getDisplayName())
                    .category(item.getCategory()).description(item.getDescription()).enabled(Integer.valueOf(1).equals(item.getEnabled()))
                    .readOnly(Integer.valueOf(1).equals(item.getReadOnly()))
                    .requiresConfirmation(Integer.valueOf(1).equals(item.getRequiresConfirmation()))
                    .sortOrder(item.getSortOrder()).build());
        }
        return ResultUtils.success(result);
    }

    @PostMapping("/tools/{toolName}/enabled")
    @AuthCheck(mustRole = "admin")
    public BaseResponse<Boolean> enabled(@PathVariable String toolName, @RequestParam boolean enabled) {
        registry.setEnabled(toolName, enabled);
        return ResultUtils.success(Boolean.TRUE);
    }

    @GetMapping("/tool-calls")
    @AuthCheck(mustRole = "admin")
    public BaseResponse<List<AgentToolCallVO>> toolCalls(@RequestParam(required = false) Long turnId) {
        QueryWrapper<AgentToolCall> wrapper = new QueryWrapper<>();
        if (turnId != null) wrapper.eq("turnId", turnId);
        wrapper.orderByDesc("id").last("LIMIT 100");
        List<AgentToolCallVO> result = new ArrayList<>();
        for (AgentToolCall item : toolCallMapper.selectList(wrapper)) {
            result.add(AgentToolCallVO.builder().id(item.getId()).turnId(item.getTurnId()).callId(item.getCallId())
                    .toolName(item.getToolName()).displayName(item.getDisplayName()).summary(item.getSummary())
                    .status(item.getStatus()).requiresConfirmation(Integer.valueOf(1).equals(item.getRequiresConfirmation()))
                    .errorCode(item.getErrorCode()).errorMessage(item.getErrorMessage()).build());
        }
        return ResultUtils.success(result);
    }
}
