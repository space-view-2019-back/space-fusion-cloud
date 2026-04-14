package com.ht.cloud.model.vo.rag;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.entity.BRagDatasetFileAccessApplyUser;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 知识库文件可访问性审批部门负责人表 VO
 *
 * @author Wh
 * @since 2026-04-09
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
public class BRagDatasetFileAccessApplyUserVo extends BRagDatasetFileAccessApplyUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用户id列表（用于前端展示）
     */
    private List<Long> userList;

    /**
     * 从实体类转换VO，并解析userIds为userList
     *
     * @param entity 实体类
     * @return VO
     */
    public static BRagDatasetFileAccessApplyUserVo convertFromEntity(BRagDatasetFileAccessApplyUser entity) {
        if (entity == null) {
            return null;
        }
        BRagDatasetFileAccessApplyUserVo vo = new BRagDatasetFileAccessApplyUserVo();
        // 复制所有父类属性
        vo.setId(entity.getId());
        vo.setUserIds(entity.getUserIds());
        vo.setDeptId(entity.getDeptId());
        vo.setCreateUserId(entity.getCreateUserId());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateUserId(entity.getUpdateUserId());
        vo.setUpdateTime(entity.getUpdateTime());

        // 解析userIds JSON为List<Long>
        if (entity.getUserIds() != null) {
            try {
                List<String> userIdStrList = JacksonUtil.jsonToList(entity.getUserIds(), String.class);
                if (CollectionUtil.isNotEmpty(userIdStrList)) {
                    vo.setUserList(userIdStrList.stream()
                            .map(Long::valueOf)
                            .collect(Collectors.toList()));
                } else {
                    vo.setUserList(new ArrayList<>());
                }
            } catch (Exception e) {
                vo.setUserList(new ArrayList<>());
            }
        } else {
            vo.setUserList(new ArrayList<>());
        }

        return vo;
    }
}