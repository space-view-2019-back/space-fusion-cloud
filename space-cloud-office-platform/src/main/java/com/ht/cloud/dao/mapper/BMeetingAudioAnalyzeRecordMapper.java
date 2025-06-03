package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.dto.meeting.extract.UpdateMeetingContentDTO;
import com.ht.cloud.model.entity.BMeetingAudioAnalyzeRecord;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-05-29
 */
public interface BMeetingAudioAnalyzeRecordMapper extends BaseMapper<BMeetingAudioAnalyzeRecord> {

    void replaceContent(UpdateMeetingContentDTO contentDTO);
}
