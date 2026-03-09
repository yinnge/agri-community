package com.agri.service.ai;

import cn.hutool.core.io.FileUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.agri.common.exception.BusinessException;
import com.agri.service.vo.FileUploadVO; // 引入 VO
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class DifyService {

    @Value("${ai.dify.api-key}")
    private String apiKey;

    @Value("${ai.dify.api-url}")
    private String baseUrl;

    @Value("${ai.dify.workflow-id}")
    private String workflowId;

    /**
     * 修复版：上传文件 (保留扩展名)
     */
    public FileUploadVO uploadFile(MultipartFile file, Long userId) {
        if (file == null || file.isEmpty()) {
            return null;
        }

        String uploadUrl = baseUrl + "/files/upload";
        String user = "user_" + userId;

        // 🟢 关键修复：手动保留原始文件名和后缀
        String originalFilename = file.getOriginalFilename();
        String suffix = FileUtil.getSuffix(originalFilename);

        // 创建带有正确后缀的临时文件 (例如: dify_upload_123.jpg)
        File tempFile = FileUtil.createTempFile("dify_upload_", "." + suffix, FileUtil.getTmpDir(), true);

        try {
            file.transferTo(tempFile);

            HttpResponse response = HttpRequest.post(uploadUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .form("file", tempFile) // Hutool 会自动读取文件名
                    .form("user", user)
                    .timeout(30000)
                    .execute();

            String body = response.body();
            log.info("Dify上传响应: {}", body);

            if (!response.isOk()) {
                throw new BusinessException("AI文件上传失败: " + body);
            }

            JSONObject json = JSONUtil.parseObj(body);
            String fileId = json.getStr("id");

            // 返回 VO
            return new FileUploadVO(fileId, originalFilename);

        } catch (Exception e) {
            log.error("Dify上传异常", e);
            throw new BusinessException("AI服务连接失败: " + e.getMessage());
        } finally {
            // 无论成功失败，删除临时文件
            FileUtil.del(tempFile);
        }
    }

    /**
     * 执行工作流
     */
    public String runWorkflow(String question, String fileId, String fileName, Long userId) {
        String workflowUrl = baseUrl + "/workflows/" + workflowId + "/run";
        String user = "user_" + userId;

        Map<String, Object> inputs = new HashMap<>();
        inputs.put("text", question); // 确保你的 Dify 变量名是 text

        // 🟢 只有当 ID 和 Name 都有时才传文件
        if (fileId != null && fileName != null && !fileId.isBlank()) {
            JSONObject fileObj = new JSONObject();
            fileObj.put("transfer_method", "local_file");
            fileObj.put("upload_file_id", fileId);

            // 类型判断逻辑是正确的，必须保留
            String suffix = FileUtil.getSuffix(fileName).toLowerCase();
            if (isImage(suffix)) {
                fileObj.put("type", "image");
            } else {
                fileObj.put("type", "document"); // PDF, DOC, TXT 必须是 document
            }

            // 确保你的 Dify 变量名是 file
            inputs.put("file", fileObj);
            log.info("正在发送文件给 Dify: ID={}, Name={}, Type={}", fileId, fileName, fileObj.get("type"));
        }

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("inputs", inputs);
        requestBody.put("response_mode", "blocking");
        requestBody.put("user", user);

        try {
            // ⭐⭐ 关键调试：打印发出的 JSON，看里面有没有 "file"
            String jsonBody = JSONUtil.toJsonStr(requestBody);
            log.info("===== 发送给 Dify 的 JSON =====");
            log.info(jsonBody);
            // 👆 运行后，请检查控制台，确认 jsonBody 里有 "file": [{"type": "...", ...}]

            // 🟢 增加超时时间到 120秒
            String result = HttpRequest.post(workflowUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(JSONUtil.toJsonStr(requestBody))
                    .timeout(120000)
                    .execute()
                    .body();

            JSONObject json = JSONUtil.parseObj(result);

            // 检查 Dify 业务层面的错误
            String status = json.getByPath("data.status", String.class);
            if ("failed".equals(status)) {
                String error = json.getByPath("data.error", String.class);
                if(error == null) error = json.getStr("message");
                log.error("工作流业务失败: {}", error);
                // 这里不要抛异常，返回错误信息给前端看，方便调试
                return "AI 响应错误: " + error;
            }

            return json.getByPath("data.outputs.output", String.class);

        } catch (Exception e) {
            log.error("Dify请求超时或异常", e);
            return "AI 思考超时，请稍后再试。";
        }
    }

    private boolean isImage(String suffix) {
        if (suffix == null) return false;
        return "jpg".equals(suffix) || "jpeg".equals(suffix) || "png".equals(suffix) ||
                "gif".equals(suffix) || "svg".equals(suffix) || "webp".equals(suffix);
    }
}