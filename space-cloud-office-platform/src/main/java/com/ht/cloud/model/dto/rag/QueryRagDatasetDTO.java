package com.ht.cloud.model.dto.rag;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingStatusShowEnum;
import com.ht.cloud.model.entity.BRagDataset;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;
import com.ht.cloud.model.vo.rag.BRagDatasetPageVo;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryRagDatasetDTO extends Page<BRagDatasetPageVo> {

    /**
     * 会议主题
     */
    private String name;


    /**
     * 登录用户id
     */
    private Long userId;

    private Boolean commonUser;
}
