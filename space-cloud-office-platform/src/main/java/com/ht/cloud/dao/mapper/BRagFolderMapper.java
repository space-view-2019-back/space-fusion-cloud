package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.entity.BRagFolder;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-05-29
 */
public interface BRagFolderMapper extends BaseMapper<BRagFolder> {
    // 获取子文件夹ID列表
    @Select("SELECT id FROM b_rag_folder WHERE parent_id = #{parentId}")
    List<Long> selectChildrenIds(@Param("parentId") Long parentId);
}
