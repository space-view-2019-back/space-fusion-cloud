package com.sf.basic.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.basic.model.entity.SResource;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-09-13
 */
public interface SResourceMapper extends BaseMapper<SResource> {

    void replacePermissionCode(@Param("parenId") Long parenId, @Param("oldCode") String oldCode, @Param("newCode") String newCode);

    void updateMoveSort(@Param("parenId") Long parentId, @Param("startSort") Integer startSort, @Param("endSort") Integer endSort, @Param("moveDown") Boolean moveDown);
}
