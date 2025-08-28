package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskDataHandleTypeDTO extends QuerySatelliteDTO {

    /**
     * 操作类型，参考TaskTypeEnum
     */
    private Integer dataType;

    /**
     * 操作类型，参考TaskDataTypeEnum
     */
    @NotNull(message = "操作类型必须填写")
    private Integer handleType;

    /**
     * 名称
     */
    private String name;

    /**
     * 选择项
     */
    private List<Object> selected;

    /**
     * 前端采用的组件
     */
    private String component;

    /**
     * 渠道
     */
    private String channel;

    /**
     * 详情
     */
    private List<TaskDataHandleTypeDTO> options;

    /**
     * 渠道名称
     */
    private String label;

    /**
     * 渠道值
     */
    private String value;

    public TaskDataHandleTypeDTO(@NotNull(message = "操作类型必须填写") Integer handleType) {
        super();
        this.handleType = handleType;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        TaskDataHandleTypeDTO other = (TaskDataHandleTypeDTO) obj;
        if (handleType == null) {
            if (other.handleType != null)
                return false;
        } else if (!handleType.equals(other.handleType))
            return false;
        return true;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((handleType == null) ? 0 : handleType.hashCode());
        return result;
    }

}
