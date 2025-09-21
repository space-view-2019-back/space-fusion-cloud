package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.meeting.extract.QueryAiMeetingDTO;
import com.ht.cloud.model.entity.BAiMeetingAudio;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-05-21
 */
public interface BAiMeetingAudioMapper extends BaseMapper<BAiMeetingAudio> {

    Page<BAiMeetingAudio> listPage(QueryAiMeetingDTO queryDto);

}
