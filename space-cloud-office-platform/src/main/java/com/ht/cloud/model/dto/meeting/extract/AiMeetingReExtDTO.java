package com.ht.cloud.model.dto.meeting.extract;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiMeetingReExtDTO  {


    /**
     * 数据ID
     */
    @NotNull
    private Long dataId;

    /**
     * 提取类型，如果为空，提取所有的
     */
    private String type;

}
