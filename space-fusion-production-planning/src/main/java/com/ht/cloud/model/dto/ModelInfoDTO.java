package com.ht.cloud.model.dto;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BModel;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.apache.logging.log4j.core.config.plugins.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 信号添加基本信息
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ModelInfoDTO {

    /**
     * ID
     */
    private Long id;

    /**
     * 型号名称
     */
    @NotBlank
    private String name;

    /**
     * 型号代号
     */
    @NotBlank
    private String code;

    /**
     * 型号类别(宇航、研发)
     */
    @NotBlank
    private String type;

    /**
     * 卫星数量
     */
    @NotNull
    private Integer satelliteCount;

    /**
     * 使用用户
     */
    @NotBlank
    private String useAccount;

    /**
     * 启动时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate runDate;

    /**
     * 计划出厂时间
     */
    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate outFactoryDate;

    /**
     * 项目经理
     */
    @NotNull
    private Long projectUserId;

    /**
     * 航天器重量（KG）
     */
    @NotNull
    private Double spaceWeight;


     public BModel transEty(Long loginId) {
         BModel model = new BModel(id,name,code,type,satelliteCount,useAccount,runDate,outFactoryDate,projectUserId,spaceWeight);
         if(ObjectUtil.isNull(id)){
             model.setCreatedAt(LocalDateTime.now());
             model.setCreatedBy(loginId);
         }else {
             model.setUpdatedAt(LocalDateTime.now());
             model.setUpdatedBy(loginId);
         }
        return model;
    }


}
