package com.sf.form.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.model.dto.wave.SfGetFormInfoListDTO;
import com.sf.core.model.vo.wave.SfDynamicFormMetadataVO;
import com.sf.core.model.vo.wave.SfWaveResourceInitiatorPermissionVo;
import com.sf.core.model.vo.wave.SfWaveResourceVo;
import com.sf.form.model.dto.SimpleGetFormInfoListDTO;
import com.sf.form.model.entity.DynamicFormMetadata;
import com.sf.form.model.enums.FormStatusEnum;
import com.sf.form.model.vo.SimpleDynamicFormMetadataVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 动态表单元数据Mapper接口
 * 提供动态表单元数据的数据库操作方法
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Mapper
public interface DynamicFormMetadataMapper extends BaseMapper<DynamicFormMetadata> {

    /**
     * 分页查询表单元数据
     *
     * @param page 分页参数
     * @param formName 表单名称（模糊查询）
     * @param formStatus 表单状态
     * @return 分页结果
     */
    IPage<DynamicFormMetadata> selectFormMetadataPage(
            Page<DynamicFormMetadata> page,
            @Param("systemId") Long systemId,
            @Param("formName") String formName,
            @Param("formStatus") Integer formStatus
    );

    /**
     * 根据表单名称查询（排除指定ID）
     *
     * @param formName 表单名称
     * @param excludeId 排除的ID
     * @return 表单元数据
     */
    DynamicFormMetadata selectByFormNameExcludeId(
            @Param("formName") String formName,
            @Param("excludeId") Long excludeId
    );

    /**
     * 根据主表名称查询
     *
     * @param mainTableName 主表名称
     * @return 表单元数据
     */
    DynamicFormMetadata selectByMainTableName(@Param("mainTableName") String mainTableName);

    /**
     * 统计表单数量按状态
     *
     * @param formStatus 表单状态
     * @return 统计数量
     */
    Long countByFormStatus(@Param("formStatus") FormStatusEnum formStatus);

    /**
     * 检查子表名称是否存在
     *
     * @param subTableName 子表名称
     * @return 是否存在
     */
    Long checkSubTableNameExists(@Param("subTableName") String subTableName);


    /**
     * 查询所有菜单资源
     *
     * @return 菜单资源列表
     */
    List<SfWaveResourceVo> findAllMenuResource();

    /**
     * 查询所有菜单资源发起权限
     *
     * @return 菜单资源发起权限列表
     */
    List<SfWaveResourceInitiatorPermissionVo> findAllMenuResourceInitPerm();

    List<SimpleDynamicFormMetadataVO> getFormInfoList(SimpleGetFormInfoListDTO dto);
}