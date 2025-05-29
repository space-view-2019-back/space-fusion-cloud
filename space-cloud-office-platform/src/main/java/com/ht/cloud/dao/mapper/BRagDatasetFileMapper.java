package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.entity.BRagDatasetFile;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 知识库主表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-05-12
 */
public interface BRagDatasetFileMapper extends BaseMapper<BRagDatasetFile> {
    // 获取文件夹中的文件外部ID
    @Select("SELECT file_out_id FROM b_rag_dataset_file WHERE folder_id IN (#{folderIds})")
    List<String> getFileOutIdsByFolderIds(@Param("folderIds") List<Long> folderIds);

    // 批量删除文件夹中的文件
    @Delete("DELETE FROM b_rag_dataset_file WHERE folder_id IN (#{folderIds})")
    int deleteByFolderIds(@Param("folderIds") List<Long> folderIds);
}
