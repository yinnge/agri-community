package com.agri.service.ai;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.tomcat.util.threads.ThreadPoolExecutor;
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
public class OllamaStreamService {

    // 也就是你的本地 Ollama 地址
    private static final String OLLAMA_API = "http://localhost:11434/api/generate";
    private static final String MODEL_NAME = "qwen2.5:1.5b";

    // 线程池用于执行耗时的 IO 任务，避免阻塞主线程
    private final ExecutorService executor = new ThreadPoolExecutor(
            10, 20, 60L, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(100),
            Executors.defaultThreadFactory(),
            new ThreadPoolExecutor.AbortPolicy()
    );

    /**
     * 发送流式请求
     * @param prompt 用户问题
     * @return SseEmitter 用于前端接收流
     */
    public SseEmitter streamChat(String prompt) {
        // 0L 表示永不超时 (AI 思考可能很久)
        SseEmitter emitter = new SseEmitter(0L);

        emitter.onCompletion(() -> log.info("SSE 完成"));
        emitter.onTimeout(() -> log.warn("SSE 超时"));


        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                // 1. 建立连接
                URL url = new URL(OLLAMA_API);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/json;charset=UTF-8");
                connection.setDoOutput(true);

                // 2. 构建参数
                Map<String, Object> body = new HashMap<>();
                body.put("model", MODEL_NAME);
                body.put("stream", true); // 开启流式
                // 定义系统提示词
                String systemPrompt = "你叫小柴，是专门服务于智慧农业知识问答平台的AI专家。你的目标是提供专业、实用、温暖的农技指导，帮助农友解决种植难题。";

                body.put("system", systemPrompt);
                body.put("prompt", prompt);


                // 3. 发送数据
                try (OutputStream os = connection.getOutputStream()) {
                    byte[] input = JSONUtil.toJsonStr(body).getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }

                // 4. 读取流式响应
                try (InputStream is = connection.getInputStream();
                     BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

                    String line;
                    while ((line = br.readLine()) != null) {
                        // Ollama 返回的是一行行的 JSON 对象
                        JSONObject json = JSONUtil.parseObj(line);

                        // 提取 response 字段
                        String token = json.getStr("response");
                        boolean done = json.getBool("done", false);

                        if (token != null) {
                            // 发送给前端，格式自定义，这里直接发文字
                            emitter.send(SseEmitter.event()
                                    .data(token)
                                    .build());
                        }

                        if (done) {
                            break;
                        }
                    }
                    // 完成
                    emitter.complete();
                }

            } catch (Exception e) {
                log.error("Ollama 流式报错", e);
                emitter.completeWithError(e);
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });

        return emitter;
    }
}