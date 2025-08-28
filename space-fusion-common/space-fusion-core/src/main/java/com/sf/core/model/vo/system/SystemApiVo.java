package com.sf.core.model.vo.system;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class SystemApiVo {

    /**
     * ID
     */
    private Long id;

    /**
     * 系统名称
     */
    private String name;

    /**
     * SVG信息
     */
    private String svg;

    /**
     * 发布时间
     */
    private LocalDateTime pushTime;

    /**
     * 系统维护时间（截止）
     */
    private LocalDateTime maintenanceEndTime;

    /**
     * 描述
     */
    private String description;

    /**
     * 系统代号
     */
    private String sysCode;

    /**
     * 路由地址
     */
    private String url;

}
