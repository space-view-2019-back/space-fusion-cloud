package com.sf.basic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.basic.model.entity.BDept;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-10-15
 */
public interface IBDeptService extends IService<BDept> {

    void batchUpdateDept(List<BDept> updateDepts);

     Map<Long,Long> hrDeptMap();

     Map<String,Long> deptNameMap();

}
