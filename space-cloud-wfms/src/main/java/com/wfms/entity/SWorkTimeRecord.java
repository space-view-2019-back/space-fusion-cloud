package com.wfms.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.wfms.entity.base.BaseEntity;
import com.wfms.enums.WorkInputType;
import com.wfms.enums.WorkRecordType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-02-27
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SWorkTimeRecord extends BaseEntity {

    /**
     * 记录类型（1.流程节点 2 流程自定义 0 工作类型）
     */
    private WorkRecordType recordType;

    /**
     * 类型ID(类型为节点是，为具体的节点ID)
     */
    private Long typeId;

    /**
     * 工作时长
     */
    private Integer workTime;

    /**
     * 填报类型（1 正常填写 2 补填）
     */
    private WorkInputType inputType;

    /**
     * 工作日期
     */
    private LocalDate workDate;

    /**
     * 描述（自定义任务）
     */
    private String description;

    /**
     * 型号ID（自定义任务）
     */
    private Long styleId;

    public SWorkTimeRecord(Long id, WorkRecordType recordType, Long typeId, Integer workTime, LocalDate workDate) {
        setId(id);
        this.workTime = workTime;
        if (isAdd()) {
            this.recordType = recordType;
            this.typeId = typeId;
            this.workDate = workDate;
            setCreateInfo();
            calcInputType();
        } else {
            setUpdateInfo();
        }
    }

    public static SWorkTimeRecord Null() {
        return null;
    }

    public SWorkTimeRecord(Long typeId, Long styleId, LocalDate workDate, String description) {
        this.typeId = typeId;
        this.styleId = styleId;
        this.workTime = 0;
        this.workDate = workDate;
        this.description = description;
        this.recordType = WorkRecordType.NODE_CUSTOM;
        setCreateInfo();
        calcInputType();
    }

    public void calcInputType() {
        this.inputType = this.createTime.toLocalDate().equals(workDate) ? WorkInputType.NORMAL : WorkInputType.CANDIDATE;
    }

}
