package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.domain.model.AgentActor;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolRegistry;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentToolConfig;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentToolConfigMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 工具注册表：把 Spring 中的 AgentTool 与数据库开关合成可执行目录。 */
@Slf4j
@Service
public class AgentToolRegistry implements ToolRegistry {

    @Resource
    private List<AgentTool> tools = Collections.emptyList();

    @Resource
    private AgentToolConfigMapper configMapper;

    private final Map<String, AgentTool> toolMap = new LinkedHashMap<>();
    private final Map<String, AgentToolConfig> configMap = new LinkedHashMap<>();

    @PostConstruct
    public void init() {
        toolMap.clear();
        for (AgentTool tool : tools) {
            if (tool != null && tool.descriptor() != null && tool.descriptor().getName() != null) {
                toolMap.put(tool.descriptor().getName(), tool);
            }
        }
        try {
            syncConfigs();
        } catch (Exception e) {
            log.warn("Agent 工具配置同步失败，将使用代码默认开关: {}", e.getMessage());
        }
    }

    @Override
    public List<AgentTool> enabledTools(AgentActor actor) {
        List<AgentTool> result = new ArrayList<>();
        for (AgentTool tool : toolMap.values()) {
            ToolDescriptor descriptor = tool.descriptor();
            if (!isEnabled(descriptor.getName())) continue;
            if (descriptor.roles().isEmpty() || (actor != null && descriptor.roles().contains(actor.isAdmin() ? "ADMIN" : "USER"))) {
                result.add(tool);
            }
        }
        return result;
    }

    @Override
    public AgentTool find(String toolName) {
        return toolMap.get(toolName);
    }

    @Override
    public synchronized boolean isEnabled(String toolName) {
        AgentToolConfig config = configMap.get(toolName);
        return config == null || Integer.valueOf(1).equals(config.getEnabled());
    }

    @Override
    public synchronized void syncConfigs() {
        configMap.clear();
        List<AgentToolConfig> rows = configMapper.selectList(new QueryWrapper<>());
        for (AgentToolConfig row : rows) {
            configMap.put(row.getToolName(), row);
        }
        for (AgentTool tool : toolMap.values()) {
            ToolDescriptor descriptor = tool.descriptor();
            AgentToolConfig existing = configMap.get(descriptor.getName());
            if (existing == null) {
                AgentToolConfig config = new AgentToolConfig();
                config.setToolName(descriptor.getName());
                config.setDisplayName(descriptor.getDisplayName());
                config.setCategory(descriptor.getCategory());
                config.setDescription(descriptor.getDescription());
                config.setEnabled(1);
                config.setReadOnly(descriptor.isReadOnly() ? 1 : 0);
                config.setRequiresConfirmation(descriptor.isRequiresConfirmation() ? 1 : 0);
                config.setTimeoutMs(descriptor.getTimeoutMs());
                config.setMaxResultSize(20);
                config.setSortOrder(descriptor.getSortOrder());
                config.setVersion(0);
                configMapper.insert(config);
                configMap.put(config.getToolName(), config);
            } else {
                existing.setDisplayName(descriptor.getDisplayName());
                existing.setCategory(descriptor.getCategory());
                existing.setDescription(descriptor.getDescription());
                existing.setReadOnly(descriptor.isReadOnly() ? 1 : 0);
                existing.setRequiresConfirmation(descriptor.isRequiresConfirmation() ? 1 : 0);
                existing.setTimeoutMs(descriptor.getTimeoutMs());
                existing.setSortOrder(descriptor.getSortOrder());
                configMapper.updateById(existing);
            }
        }
    }

    public List<AgentToolConfig> listConfigs() {
        return configMapper.selectList(new QueryWrapper<AgentToolConfig>().orderByAsc("sortOrder"));
    }

    public AgentToolConfig setEnabled(String toolName, boolean enabled) {
        AgentToolConfig config = configMap.get(toolName);
        if (config == null) {
            syncConfigs();
            config = configMap.get(toolName);
        }
        if (config == null) throw new IllegalArgumentException("工具不存在");
        config.setEnabled(enabled ? 1 : 0);
        configMapper.updateById(config);
        return config;
    }
}