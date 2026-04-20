package com.ht.cloud.model.dto.rag;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.entity.BRagDatasetFileAccessApply;
import com.ht.cloud.model.vo.rag.BRagDatasetFileAccessApplyFileVo;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 知识库文件可访问性审批记录表 VO
 *
 * @author Wh
 * @since 2026-04-10
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
public class BRagDatasetFileAccessApplyCardDataDTO extends BRagDatasetFileAccessApply implements Serializable {

    private static final long serialVersionUID = 1L;


    /**
     * 文件详情列表（包含文件id、文件名、剩余下载次数）
     */
    private List<BRagDatasetFileAccessApplyFileCardDataDTO> fileList;

    /**
     * 从实体类转换VO，并解析fileIds为fileIdList
     *
     * @param entity 实体类
     * @return VO
     */
    public static BRagDatasetFileAccessApplyCardDataDTO convertFromEntity(BRagDatasetFileAccessApply entity) {
        if (entity == null) {
            return null;
        }
        BRagDatasetFileAccessApplyCardDataDTO vo = new BRagDatasetFileAccessApplyCardDataDTO();
        // BeanCopy
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}