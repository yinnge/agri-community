package com.agri.service.ai;

import cn.hutool.core.io.FileUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.tomcat.util.threads.ThreadPoolExecutor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class DifyStreamService {

    @Value("${ai.dify.api-key}")
    private String apiKey;

    @Value("${ai.dify.api-url}")
    private String baseUrl;

    @Value("${ai.dify.workflow-id}")
    private String workflowId;

    // 线程池处理异步流
    private final ExecutorService executor = new ThreadPoolExecutor(
            10, 20, 60L, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(100),
            Executors.defaultThreadFactory(),
            new ThreadPoolExecutor.AbortPolicy()
    );

    /**
     * 流式调用 Dify 工作流
     */
    public SseEmitter streamWorkflow(String question, String fileId, String fileName, Long userId) {
        SseEmitter emitter = new SseEmitter(0L); // 无限超时

        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                String workflowUrl = baseUrl + "/workflows/" + workflowId + "/run";
                String user = "user_" + userId;

                // 1. 构建参数 (跟之前一样，只是 response_mode 变了)
                Map<String, Object> inputs = new HashMap<>();
                inputs.put("text", question);

                if (fileId != null && fileName != null && !fileId.isBlank()) {
                    JSONObject fileObj = new JSONObject();
                    fileObj.put("transfer_method", "local_file");
                    fileObj.put("upload_file_id", fileId);
                    fileObj.put("type", isImage(FileUtil.getSuffix(fileName)) ? "image" : "document");
                    fileObj.put("name", fileName);
                }

                Map<String, Object> requestBody = new HashMap<>();
                requestBody.put("inputs", inputs);
                requestBody.put("response_mode", "streaming"); // ⭐ 关键：流式模式
                requestBody.put("user", user);

                // 2. 发起请求
                URL url = new URL(workflowUrl);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Authorization", "Bearer " + apiKey);
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setDoOutput(true);

                try (OutputStream os = connection.getOutputStream()) {
                    os.write(JSONUtil.toJsonStr(requestBody).getBytes(StandardCharsets.UTF_8));
                }

                // 3. 读取流
                try (InputStream is = connection.getInputStream();
                     BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

                    String line;
                    while ((line = br.readLine()) != null) {
                        // Dify 的流格式是: data: {...}
                        if (line.startsWith("data: ")) {
                            String jsonStr = line.substring(6); // 去掉 "data: "
                            try {
                                JSONObject json = JSONUtil.parseObj(jsonStr);
                                String event = json.getStr("event");

                                // 🎯 重点关注 text_chunk 事件
                                if ("text_chunk".equals(event)) {
                                    String text = json.getByPath("data.text", String.class);
                                    if (text != null) {
                                        // 推送给前端
                                        emitter.send(text);
                                    }
                                }
                                // 🏁 结束事件
                                else if ("workflow_finished".equals(event)) {
                                    // 可以在这里获取完整的 outputs
                                    // String finalOutput = json.getByPath("data.outputs.output", String.class);
                                    emitter.complete();
                                    break;
                                }
                                // ❌ 错误处理
                                else if ("error".equals(event) || (json.containsKey("status") && "failed".equals(json.getStr("status")))) {
                                    emitter.send("AI 执行出错: " + json.getStr("error"));
                                    emitter.complete();
                                    break;
                                }

                            } catch (Exception e) {
                                // 忽略解析错误 (比如 ping 事件)
                            }
                        }
                    }
                }

            } catch (Exception e) {
                log.error("Dify 流式调用异常", e);
                emitter.completeWithError(e);
            } finally {
                if (connection != null) connection.disconnect();
            }
        });

        return emitter;
    }

    private boolean isImage(String suffix) {
        if (suffix == null) return false;
        String s = suffix.toLowerCase();
        return "jpg".equals(s) || "jpeg".equals(s) || "png".equals(s) || "gif".equals(s) || "webp".equals(s);
    }
}