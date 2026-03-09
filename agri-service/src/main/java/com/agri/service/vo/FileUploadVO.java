package com.agri.service.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class FileUploadVO {
    private String id;       // Dify 的 file_id
    private String name;     // 原始文件名 (带后缀)
}