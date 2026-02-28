package com.sf.quality.model.dto.processPlan;

import cn.hutool.core.collection.CollectionUtil;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 流程策划节点保存DTO
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessPlanNodeJoinSaveDTO {

    /**
     * 目标表单id
     */
    @NotNull(message = "目标表单id不能为空")
    private Long targetFormId;

    /**
     * 检查/记录人员列表
     */
    @NotEmpty(message = "检查/记录人员列表不能为空")
    @Size(min = 1, message = "检查/记录人员至少有1个")
    private List<Long> checkRecordUserIdList;

    /**
     * 复核人员列表
     */
    @NotEmpty(message = "复核人员列表不能为空")
    @Size(min = 1, message = "复核人员至少有1个")
    private List<Long> reviewUserIdList;

    /**
     * 批准人员列表
     */
    @NotEmpty(message = "批准人员列表不能为空")
    @Size(min = 1, message = "批准人员至少有1个")
    private List<Long> approveUserIdList;

    /**
     * 默认值配置列表
     */
    @Valid
    private List<ProcessPlanNodeJoinDefaultValueSaveDTO> defaultValueList;


    /**
     * 检查/记录人员列表(json数组)（前端不传）
     */
    private String checkRecordUserIds;

    /**
     * 复核人员列表(json数组)（前端不传）
     */
    private String reviewUserIds;

    /**
     * 批准人员列表(json数组)（前端不传）
     */
    private String approveUserIds;

    /**
     * 组织数据
     */
    public void makeData(){
        if(CollectionUtil.isNotEmpty(this.checkRecordUserIdList)){
            // 转换成String List
            this.checkRecordUserIds = JacksonUtil.toJsonString(this.checkRecordUserIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            this.checkRecordUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }
        if(CollectionUtil.isNotEmpty(this.reviewUserIdList)){
            // 转换成String List
            this.reviewUserIds = JacksonUtil.toJsonString(this.reviewUserIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            this.reviewUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }
        if(CollectionUtil.isNotEmpty(this.approveUserIdList)){
            // 转换成String List
            this.approveUserIds = JacksonUtil.toJsonString(this.approveUserIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            this.approveUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }
    }
} 