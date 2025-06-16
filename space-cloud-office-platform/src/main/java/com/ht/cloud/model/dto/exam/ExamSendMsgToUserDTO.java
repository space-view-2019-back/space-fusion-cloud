package com.ht.cloud.model.dto.exam;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamSendMsgToUserDTO {

    /**
     * 考试任务id
     */
    @NotNull(message = "考试任务id不能为空")
    private Long examTaskId;


    /**
     * 用户idList 前端不传
     */
    @NotEmpty(message = "用户idList不能为空")
    private List<Long> userIdList;

}
