package com.ht.cloud.model.vo.meeting;

import com.ht.cloud.model.entity.BMeeting;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetingRoomSortInfoVo {

    /**
     * id
     */
    private Long id;

    /**
     * 会议名称
     */
    private String name;

    /**
     * 排序
     */
    private Integer sort;

}
