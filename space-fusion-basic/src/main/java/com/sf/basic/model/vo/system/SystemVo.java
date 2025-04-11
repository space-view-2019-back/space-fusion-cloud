package com.sf.basic.model.vo.system;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.basic.model.enums.ResourceRelateTypeEnum;
import com.sf.basic.model.enums.SystemStatusEnum;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class SystemVo {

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
     * 系统状态（0 维护中  1 正常运行 2 停止使用 ）
     */
    private SystemStatusEnum status;

    /**
     * 发布时间
     */
    private LocalDateTime pushTime;

    /**
     * 系统维护时间（截止）
     */
    private LocalDateTime maintEndTime;

    /**
     * 关联类型（0:未关联,1-卫星；2-卫星分系统,）
     */
    private ResourceRelateTypeEnum relatedType;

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
