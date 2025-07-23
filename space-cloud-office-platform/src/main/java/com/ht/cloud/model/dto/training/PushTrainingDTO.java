package com.ht.cloud.model.dto.training;

import com.ht.cloud.enums.TrainingStatusEnum;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PushTrainingDTO {

    /**
     * 数据ID
     */
    @NotNull
    private Long id;

    /**
     * 状态操作  1 发布  3 取消
     */
    @NotNull
    private TrainingStatusEnum status;


}
