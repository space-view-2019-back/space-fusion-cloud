package com.ht.cloud.model.dto.meeting;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;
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
@EqualsAndHashCode(callSuper = true)
public class MeetingRoomUpdateSortDTO extends Page<MeetingRoomVo> {

    /**
     * id
     */
    @NotNull(message = "id不能为空")
    private Long id;

    /**
     * 排序
     */
    @NotNull(message = "排序不能为空")
    private Integer sort;
}
