package com.agri.web.controller;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import com.agri.common.result.Result;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Tag(name = "文件上传")
@RestController
@RequestMapping("/api/file")
@Slf4j
public class FileController {

    // 这里的路径你可以改成你电脑上的实际路径，比如 "D:/agri_uploads/"
    // 注意最后要带斜杠
    private static final String UPLOAD_DIR = "C:/uploads/";
    // 服务器访问前缀
    private static final String SERVER_URL = "http://localhost:8080/uploads/";

    @PostMapping("/upload")
    public Result<Map<String, String>> upload(MultipartFile file) {
        if (file.isEmpty()) return Result.error("文件为空");

        try {
            // 1. 确保目录存在
            File dir = new File(UPLOAD_DIR);
            if (!dir.exists()) dir.mkdirs();

            // 2. 生成新文件名 (防止重名)
            String originalFilename = file.getOriginalFilename();
            String suffix = FileUtil.getSuffix(originalFilename);
            String fileName = IdUtil.simpleUUID() + "." + suffix;

            // 3. 保存文件
            File dest = new File(UPLOAD_DIR + fileName);
            file.transferTo(dest);

            // 4. 返回 URL
            String url = SERVER_URL + fileName;

            // 返回 URL 和 文件名(给Dify用)
            Map<String, String> map = new HashMap<>();
            map.put("url", url);
            map.put("fileName", fileName); // Dify 有时需要原名，或者你把 fileName 当 fileId 用

            return Result.success(map);

        } catch (IOException e) {
            log.error("上传失败", e);
            return Result.error("上传失败");
        }
    }
}