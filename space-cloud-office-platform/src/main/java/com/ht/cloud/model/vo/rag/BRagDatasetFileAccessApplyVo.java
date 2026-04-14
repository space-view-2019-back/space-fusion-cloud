package com.ht.cloud.model.vo.rag;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.entity.BRagDatasetFileAccessApply;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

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
public class BRagDatasetFileAccessApplyVo extends BRagDatasetFileAccessApply implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 文件id列表（用于前端展示）
     */
    private List<Long> fileIdList;

    /**
     * 文件详情列表（包含文件id、文件名、剩余下载次数）
     */
    private List<BRagDatasetFileAccessApplyFileVo> fileList;

    /**
     * 从实体类转换VO，并解析fileIds为fileIdList
     *
     * @param entity 实体类
     * @return VO
     */
    public static BRagDatasetFileAccessApplyVo convertFromEntity(BRagDatasetFileAccessApply entity) {
        if (entity == null) {
            return null;
        }
        BRagDatasetFileAccessApplyVo vo = new BRagDatasetFileAccessApplyVo();
        // 复制所有父类属性
        vo.setId(entity.getId());
        vo.setUserId(entity.getUserId());
        vo.setFileIds(entity.getFileIds());
        vo.setApplyStatus(entity.getApplyStatus());
        vo.setCreateUserId(entity.getCreateUserId());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateUserId(entity.getUpdateUserId());
        vo.setUpdateTime(entity.getUpdateTime());
        vo.setAccessStartTime(entity.getAccessStartTime());
        vo.setAccessEndTime(entity.getAccessEndTime());
        vo.setAccessType(entity.getAccessType());
        vo.setDatasetId(entity.getDatasetId());
        vo.setProcessId(entity.getProcessId());
        vo.setApplyReason(entity.getApplyReason());

        // 解析fileIds JSON为List<Long>
        if (entity.getFileIds() != null) {
            try {
                List<String> fileIdStrList = JacksonUtil.jsonToList(entity.getFileIds(), String.class);
                if (CollectionUtil.isNotEmpty(fileIdStrList)) {
                    vo.setFileIdList(fileIdStrList.stream()
                            .map(Long::valueOf)
                            .collect(Collectors.toList()));
                } else {
                    vo.setFileIdList(new ArrayList<>());
                }
            } catch (Exception e) {
                vo.setFileIdList(new ArrayList<>());
            }
        } else {
            vo.setFileIdList(new ArrayList<>());
        }

        return vo;
    }
}