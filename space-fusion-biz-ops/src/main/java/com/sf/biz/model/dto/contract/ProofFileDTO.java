package com.sf.biz.model.dto.contract;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 证明材料文件DTO
 * <p>
 * 前端先调用文件上传接口拿到 fileUrl，再随业务请求提交；
 * 结构对齐项目附件（r_projects_attachment）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "证明材料文件DTO")
public class ProofFileDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 文件名
     */
    @Schema(description = "文件名，非必填")
    private String fileName;

    /**
     * 文件访问地址
     */
    @Schema(description = "文件访问地址，必填；文件上传后返回的访问地址", requiredMode = Schema.RequiredMode.REQUIRED)
    private String fileUrl;

    /**
     * 文件大小（字节）
     */
    @Schema(description = "文件大小（字节），非必填")
    private Long fileSize;
}
