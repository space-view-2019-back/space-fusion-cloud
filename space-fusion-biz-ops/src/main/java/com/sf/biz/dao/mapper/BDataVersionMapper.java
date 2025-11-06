package com.sf.biz.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.version.DataVersionQueryDTO;
import com.sf.biz.model.entity.BDataVersion;
import com.sf.biz.model.vo.version.DataVersionQueryVO;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-10-21
 */
public interface BDataVersionMapper extends BaseMapper<BDataVersion> {

    void removeData(@Param("tableName") String tableName,@Param("dataId") Long dataId);

    void resetDataVersion(@Param("versionId")  Long versionId,  @Param("tableName") String tableName,@Param("dataId") Long dataId);

    void executeUpdateSql(@Param("sql") String sql);

    BDataVersion getLast(@Param("dataId") Long dataId);

    Page<DataVersionQueryVO> listPage(DataVersionQueryDTO queryDTO);

    DataVersionQueryVO detail(@Param("dataId") Long dataId);
}
