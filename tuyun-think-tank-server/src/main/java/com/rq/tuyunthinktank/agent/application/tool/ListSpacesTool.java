package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.domain.model.AgentActor;
import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.manage.auth.SpaceUserAuthManager;
import com.rq.tuyunthinktank.manage.auth.model.SpaceUserPermissionConstant;
import com.rq.tuyunthinktank.model.entity.Space;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.service.SpaceService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A01：列出当前用户可查看或可上传的空间。 */
@Component
public class ListSpacesTool implements AgentTool {
    @Resource private SpaceService spaceService;
    @Resource private SpaceUserAuthManager authManager;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("list_spaces").displayName("可用图库").category("空间")
                .description("列出当前登录用户可以查看或上传的图库空间。purpose=upload 时只返回有上传权限的空间。")
                .inputSchema(AgentSchema.schema(Map.of("purpose", AgentSchema.enumProperty("string", "用途", "view", "upload")), "purpose"))
                .readOnly(true).requiresConfirmation(false).timeoutMs(8000).sortOrder(10).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        AgentActor actor = context.getActor();
        User user = actor.getUser();
        String purpose = AgentToolArguments.text(args, "purpose", "view");
        if (user == null) return ToolResult.denied("请先登录后查看图库");
        boolean upload = "upload".equalsIgnoreCase(purpose);
        List<Map<String, Object>> spaces = new ArrayList<>();
        List<Space> candidates = spaceService.list(new QueryWrapper<Space>().eq("isDelete", 0).orderByAsc("createTime"));
        for (Space space : candidates) {
            List<String> permissions = authManager.getPermissionList(space, user);
            boolean visible = permissions.contains(SpaceUserPermissionConstant.PICTURE_VIEW);
            boolean writable = permissions.contains(SpaceUserPermissionConstant.PICTURE_UPLOAD);
            if (!visible || (upload && !writable)) continue;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("spaceId", space.getId());
            item.put("name", space.getSpaceName());
            item.put("spaceType", space.getSpaceType());
            item.put("permissions", permissions);
            spaces.add(item);
        }
        return ToolResult.ok(spaces.isEmpty() ? "当前没有符合条件的企业图库" : "已找到可用图库",
                Map.of("spaces", spaces, "purpose", purpose));
    }
}