package com.rq.tuyunthinktank.agent.api.controller;

import com.rq.tuyunthinktank.agent.api.dto.AgentChatCreateRequest;
import com.rq.tuyunthinktank.agent.api.dto.AgentChatTitleRequest;
import com.rq.tuyunthinktank.agent.api.dto.AgentConfirmationRequest;
import com.rq.tuyunthinktank.agent.api.dto.AgentSelectionRequest;
import com.rq.tuyunthinktank.agent.api.dto.AgentTurnRequest;
import com.rq.tuyunthinktank.agent.api.vo.AgentAttachmentVO;
import com.rq.tuyunthinktank.agent.api.vo.AgentChatDetailVO;
import com.rq.tuyunthinktank.agent.api.vo.AgentChatVO;
import com.rq.tuyunthinktank.agent.api.vo.AgentFollowupVO;
import com.rq.tuyunthinktank.agent.api.vo.AgentTurnStartVO;
import com.rq.tuyunthinktank.agent.application.service.AgentAttachmentService;
import com.rq.tuyunthinktank.agent.application.service.AgentChatService;
import com.rq.tuyunthinktank.agent.application.service.AgentCandidateService;
import com.rq.tuyunthinktank.agent.application.service.AgentTurnService;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentAttachment;
import com.rq.tuyunthinktank.annotation.AuthCheck;
import com.rq.tuyunthinktank.annotation.RateLimiter;
import com.rq.tuyunthinktank.common.BaseResponse;
import com.rq.tuyunthinktank.common.ResultUtils;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.service.UserService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

/** 图库 Agent REST 与 SSE 入口。 */
@RestController
@RequestMapping("/agent")
public class AgentChatController {
    @Resource private UserService userService;
    @Resource private AgentChatService chatService;
    @Resource private AgentTurnService turnService;
    @Resource private AgentCandidateService candidateService;
    @Resource private AgentAttachmentService attachmentService;

    @PostMapping("/chat")
    @AuthCheck(mustRole = "user")
    public BaseResponse<AgentChatVO> createChat(@RequestBody(required = false) AgentChatCreateRequest request,
                                                HttpServletRequest httpRequest) {
        User user = userService.getLoginUser(httpRequest);
        String title = request == null ? null : request.getTitle();
        return ResultUtils.success(chatService.toVO(chatService.createChat(user.getId(), title,
                request == null ? null : request.getContextSpaceId())));
    }

    @GetMapping("/chat/list")
    @AuthCheck(mustRole = "user")
    public BaseResponse<List<AgentChatVO>> listChats(HttpServletRequest request) {
        return ResultUtils.success(chatService.listChats(userService.getLoginUser(request).getId()));
    }

    @GetMapping("/chat/{chatId}")
    @AuthCheck(mustRole = "user")
    public BaseResponse<AgentChatDetailVO> detail(@PathVariable Long chatId, HttpServletRequest request) {
        return ResultUtils.success(chatService.detail(chatId, userService.getLoginUser(request).getId()));
    }

    @PatchMapping("/chat/{chatId}/title")
    @AuthCheck(mustRole = "user")
    public BaseResponse<AgentChatVO> renameChat(@PathVariable Long chatId,
                                                @RequestBody AgentChatTitleRequest body,
                                                HttpServletRequest request) {
        User user = userService.getLoginUser(request);
        return ResultUtils.success(chatService.renameChat(chatId, user.getId(), body == null ? null : body.getTitle()));
    }

    @DeleteMapping("/chat/{chatId}")
    @AuthCheck(mustRole = "user")
    public BaseResponse<Boolean> deleteChat(@PathVariable Long chatId, HttpServletRequest request) {
        return ResultUtils.success(chatService.deleteChat(chatId, userService.getLoginUser(request).getId()));
    }

    @GetMapping("/chat/{chatId}/candidate-batches/latest")
    @AuthCheck(mustRole = "user")
    public BaseResponse<Map<String, Object>> latestBatch(@PathVariable Long chatId, HttpServletRequest request) {
        chatService.getOwnedChat(chatId, userService.getLoginUser(request).getId());
        return ResultUtils.success(candidateService.latestBatch(chatId));
    }
    @GetMapping("/chat/{chatId}/followups")
    @AuthCheck(mustRole = "user")
    public BaseResponse<AgentFollowupVO> followups(@PathVariable Long chatId, HttpServletRequest request) {
        return ResultUtils.success(chatService.followups(chatId, userService.getLoginUser(request).getId()));
    }

    @PostMapping("/chat/{chatId}/turn")
    @AuthCheck(mustRole = "user")
    @RateLimiter(key = "agentTurn", time = 60, count = 30)
    public BaseResponse<AgentTurnStartVO> startTurn(@PathVariable Long chatId, @RequestBody AgentTurnRequest body,
                                                     HttpServletRequest request) {
        return ResultUtils.success(turnService.start(chatId, body, userService.getLoginUser(request)));
    }

    @GetMapping(value = "/turn/{turnId}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @AuthCheck(mustRole = "user")
    public SseEmitter events(@PathVariable Long turnId,
                             @RequestParam(required = false) Integer afterSeq,
                             @RequestHeader(value = "Last-Event-ID", required = false) String lastEventId,
                             HttpServletRequest request) {
        Integer seq = afterSeq;
        if (seq == null && lastEventId != null && lastEventId.contains(":")) {
            try { seq = Integer.valueOf(lastEventId.substring(lastEventId.lastIndexOf(':') + 1)); } catch (NumberFormatException ignored) { }
        }
        return turnService.events(turnId, userService.getLoginUser(request).getId(), seq);
    }

    @PostMapping("/turn/{turnId}/cancel")
    @AuthCheck(mustRole = "user")
    public BaseResponse<Boolean> cancel(@PathVariable Long turnId, HttpServletRequest request) {
        turnService.cancel(turnId, userService.getLoginUser(request).getId());
        return ResultUtils.success(true);
    }

    @PostMapping("/selection")
    @AuthCheck(mustRole = "user")
    public BaseResponse<Boolean> select(@RequestBody AgentSelectionRequest body, HttpServletRequest request) {
        User user = userService.getLoginUser(request);
        turnService.select(body.getChatId(), body.getBatchId(), body.getItemId(),
                Boolean.TRUE.equals(body.getSelected()), user.getId());
        return ResultUtils.success(true);
    }

    @PostMapping("/confirm")
    @AuthCheck(mustRole = "user")
    public BaseResponse<Boolean> confirm(@RequestBody AgentConfirmationRequest body, HttpServletRequest request) {
        User user = userService.getLoginUser(request);
        turnService.confirm(body.getToolCallId(), user.getId(), body.getToken(), Boolean.TRUE.equals(body.getConfirmed()));
        return ResultUtils.success(true);
    }

    @PostMapping(value = "/attachment", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @AuthCheck(mustRole = "user")
    public BaseResponse<AgentAttachmentVO> upload(@RequestParam("file") MultipartFile file,
                                                   HttpServletRequest request) throws Exception {
        User user = userService.getLoginUser(request);
        AgentAttachment attachment = attachmentService.upload(file, user.getId());
        return ResultUtils.success(AgentAttachmentVO.builder().id(attachment.getId())
                .originalName(attachment.getOriginalName()).contentType(attachment.getContentType())
                .size(attachment.getSize()).previewUrl("/api/agent/attachment/" + attachment.getId()).build());
    }

    @GetMapping("/attachment/{id}")
    @AuthCheck(mustRole = "user")
    public ResponseEntity<byte[]> attachment(@PathVariable String id, HttpServletRequest request) throws Exception {
        AgentAttachment attachment = attachmentService.getOwned(id, userService.getLoginUser(request).getId());
        byte[] bytes = Files.readAllBytes(attachmentService.path(attachment));
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(
                attachment.getContentType() == null ? "application/octet-stream" : attachment.getContentType())).body(bytes);
    }

    @GetMapping("/edit/preview/{taskId}")
    @AuthCheck(mustRole = "user")
    public ResponseEntity<byte[]> editPreview(@PathVariable Long taskId, HttpServletRequest request) throws Exception {
        byte[] bytes = turnService.preview(taskId, userService.getLoginUser(request).getId());
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(bytes);
    }
}