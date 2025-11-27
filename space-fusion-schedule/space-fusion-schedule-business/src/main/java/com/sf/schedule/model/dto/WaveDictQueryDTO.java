package com.sf.schedule.model.dto;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * Wave字典查询DTO
 *
 * @author Wh
 * @since 2025-11-24
 */
@Data
@Accessors(chain = true)
public class WaveDictQueryDTO {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 系统id
     */
    private Long systemId;

    /**
     * 服务根路径（模糊查询）
     */
    private String servicePath;

    /**
     * 当前页
     */
    private Long current = 1L;

    /**
     * 每页条数
     */
    private Long size = 10L;
}

