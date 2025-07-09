package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.dto.exam.QueryExamAnswerRecordSortDTO;
import com.ht.cloud.model.entity.BExamAnswerRecord;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 答题记录表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
public interface BExamAnswerRecordMapper extends BaseMapper<BExamAnswerRecord> {

    List<BExamAnswerRecord> listSort(QueryExamAnswerRecordSortDTO dto);
}
