package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SfProcessStatusEnum {

    /**
     * 0 - 撤销状态
     * 表示流程已经被撤销，不再继续进行。
     */
    REVOKED(0, "已撤销"),

    /**
     * 1 - 未开始
     * 表示流程当前正在进行中。
     */
    UN_START(1, "未开始"),

    /**
     * 2 - 流程中
     * 表示流程当前正在进行中。
     */
    IN_PROGRESS(2, "流程中"),

    /**
     * 3- 拒绝状态
     * 表示流程已被拒绝，无法继续进行。
     */
    REJECTED(3, "已拒绝"),

    /**
     * 4 - 完成状态
     * 表示流程已经完成，所有操作都已经结束。
     */
    COMPLETED(4, "已通过");

    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static SfProcessStatusEnum getEnum(Integer status) {
        SfProcessStatusEnum[] enums = SfProcessStatusEnum.values();
        for (SfProcessStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

    public boolean unHandle() {
        return !SfProcessStatusEnum.IN_PROGRESS.equals(this);
    }

    public String imageName() {
        return String.format("https://common-assets.obs.cn-south-1.myhuaweicloud.com/space-fusion/oa/image/%s1.png", name());
    }

    public boolean isOperate() {
        return SfProcessStatusEnum.REJECTED.equals(this) || SfProcessStatusEnum.COMPLETED.equals(this);
    }

}
