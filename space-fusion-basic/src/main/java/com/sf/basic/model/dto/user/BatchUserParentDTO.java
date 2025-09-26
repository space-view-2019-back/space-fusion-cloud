package com.sf.basic.model.dto.user;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 用户编辑上级信息
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BatchUserParentDTO {

    /**
     * 用户id
     */
    @NotEmpty(message = "用户id勾选列表不能为空")
    private List<Long> userIdList;

    /**
     * 上级id
     */
    private Long parentId;

    /**
     * 业务上级id
     */
    private Long buParentId;
}
