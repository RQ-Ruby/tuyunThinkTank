package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.domain.tool.AgentToolReporter;
import com.RQ.tuyunthinktank.agent.domain.tool.CandidatePicture;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/** 工具执行期间的候选事件出口。 */
@Service
public class AgentToolReporterImpl implements AgentToolReporter {

    @Resource
    private AgentCandidateService candidateService;

    @Override
    public Map<String, Object> publishCandidates(ToolContext context, String sourceTool, String title,
                                                 Map<String, Object> scope, List<CandidatePicture> pictures) {
        return candidateService.publish(context, sourceTool, title, scope, pictures);
    }
}