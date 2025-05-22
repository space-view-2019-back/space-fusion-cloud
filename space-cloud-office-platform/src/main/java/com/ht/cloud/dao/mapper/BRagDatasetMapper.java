package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.meeting.QueryMeetingDTO;
import com.ht.cloud.model.dto.rag.QueryRagDatasetDTO;
import com.ht.cloud.model.dto.rag.QueryRagUserViewDatasetDTO;
import com.ht.cloud.model.entity.BRagDataset;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.meeting.MeetingPageVo;
import com.ht.cloud.model.vo.rag.BRagDatasetPageVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 知识库主表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-05-12
 */
public interface BRagDatasetMapper extends BaseMapper<BRagDataset> {
    Page<BRagDatasetPageVo> listPage(QueryRagDatasetDTO queryDto);

    /**
     * decrFileNum
     */
    int decrFileNum(@Param("id")Long id, @Param("increment")Integer increment);


    List<BRagDataset> userViewDatasetList(QueryRagUserViewDatasetDTO queryDto);
}
