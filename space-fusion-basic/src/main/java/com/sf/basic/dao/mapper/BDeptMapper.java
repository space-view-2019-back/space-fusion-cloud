package com.sf.basic.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.basic.model.entity.BDept;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-10-15
 */
public interface BDeptMapper extends BaseMapper<BDept> {

    void batchUpdateDept(@Param("dataList") List<BDept> updateDepts);
}
