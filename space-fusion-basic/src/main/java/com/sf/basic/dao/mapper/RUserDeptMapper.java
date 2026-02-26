package com.sf.basic.dao.mapper;

import com.sf.basic.model.entity.RUserDept;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.core.model.vo.user.SysUserDeptVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-08-14
 */
public interface RUserDeptMapper extends BaseMapper<RUserDept> {

    List<SysUserDeptVO> getUserListDept(@Param("userIdList") List<Long> userIdList);

}
