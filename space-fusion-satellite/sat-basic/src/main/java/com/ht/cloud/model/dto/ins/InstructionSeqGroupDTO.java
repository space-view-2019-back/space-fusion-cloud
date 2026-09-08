package com.ht.cloud.model.dto.ins;

import cn.hutool.core.util.IdUtil;
import com.ht.cloud.model.entity.BUserSequence;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "指令序列分组请求参数")
public class InstructionSeqGroupDTO {

    @NotBlank(message = "指令序号名不能为空")
    @Schema(description = "指令序号名", requiredMode = Schema.RequiredMode.REQUIRED)
    private String groupName;

    @Schema(description = "指令序列列表")
    private List<InstructionSeqDTO> seqList;

    public InstructionSeqGroupDTO(String groupName) {
        this.groupName = groupName;
    }

    public BUserSequence transSeq(Long userId, LocalDateTime now) {
        BUserSequence userSequence = new BUserSequence();
        userSequence.setId(IdUtil.getSnowflakeNextId());
        userSequence.setName(groupName);
        userSequence.setDescription("批量导入");
        userSequence.setUserId(userId);
        userSequence.setInsertTime(now);
        return userSequence;

    }
}
