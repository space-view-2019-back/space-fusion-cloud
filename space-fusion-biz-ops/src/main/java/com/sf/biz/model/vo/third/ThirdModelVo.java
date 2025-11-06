package com.sf.biz.model.vo.third;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.entity.RRevenueSchemeNode;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;

@Data
@NoArgsConstructor
public class ThirdModelVo {

    /**
     * ID
     */
    private Long id;

    /**
     * 型号名称
     */
    private String name;

    /**
     * 型号代号
     */
    private String code;

    /**
     * 型号类别(宇航、研发)
     */
    private String type;

    /**
     * 卫星数量
     */
    private Integer satelliteCount;

    /**
     * 使用用户
     */
    private String useAccount;

    /**
     * 启动时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate runDate;

    /**
     * 项目经理
     */
    private Long projectUserId;


    public BProjects transEty() {
        return BProjects.builder().id(getId())
                .fromSync(true)
                .projectName(getName())
                .projectNumber(getCode())
                .projectAbbreviation(getCode())
                .customerName(getUseAccount())
                .projectCategory(getType())
                .startTime(getRunDate())
                .delFlag(DeleteFlagEnum.NORMAL)
                .versionId(IdUtil.getSnowflakeNextId())
                .requestId(IdUtil.getSnowflakeNextId())
                .projectLeaderId(getProjectUserId()).build();
    }
}
