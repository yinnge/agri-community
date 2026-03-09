package com.agri.web.controller;


import com.agri.common.context.UserContext;
import com.agri.common.result.Result;
import com.agri.service.ai.DifyService;
import com.agri.service.ai.DifyStreamService;
import com.agri.service.ai.OllamaStreamService;
import com.agri.service.vo.FileUploadVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Tag(name = "AI 功能测试")
@RestController
@RequestMapping("/api/test/ai")
@RequiredArgsConstructor // Lombok 自动生成构造函数注入
public class AiTestController {

    private final DifyService difyService;
    private final OllamaStreamService ollamaStreamService;


    // ============ 测试 1: Dify 社区发帖流程 (先传图，再问答) ============

    @Operation(summary = "1. 上传图片/文档到 Dify")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<FileUploadVO> upload(@RequestParam("file") MultipartFile file) { // 返回 VO
        // 模拟用户ID 888
        FileUploadVO vo = difyService.uploadFile(file, UserContext.getUserId());
        return Result.success(vo);
    }

    @Operation(summary = "2. 调用工作流")
    @PostMapping("/ask-workflow")
    public Result<String> askWorkflow(
            @RequestParam("question") String question,
            // required = false 允许不传
            @RequestParam(value = "fileId", required = false) String fileId,
            @RequestParam(value = "fileName", required = false) String fileName) {

        // 打印一下参数，确认 Swagger 传进来了
        System.out.println("收到请求: q=" + question + ", id=" + fileId + ", name=" + fileName);

        String answer = difyService.runWorkflow(question, fileId, fileName, UserContext.getUserId());
        return Result.success(answer);
    }

    // ============ 测试 2: Ollama 纯流式助手 ============

    @Operation(summary = "3. Ollama 流式对话")
    @GetMapping(value = "/chat-stream", produces = "text/event-stream;charset=UTF-8")
    public SseEmitter chatStream(@RequestParam("prompt") String prompt) {
        // 浏览器直接访问这个接口，会看到字一个个蹦出来
        return ollamaStreamService.streamChat(prompt);
    }

    @Autowired
    private DifyStreamService difyStreamService;

    @Operation(summary = "3. Dify 工作流流式对话 (SSE)")
    @GetMapping(value = "/workflow-stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter workflowStream(
            @RequestParam("question") String question,
            @RequestParam(value = "fileId",required = false) String fileId,
            @RequestParam(value = "fileName", required = false) String fileName) {

        // 记得把 888L 改成 UserContext.getUserId()
        return difyStreamService.streamWorkflow(question, fileId, fileName, UserContext.getUserId());
    }
}
