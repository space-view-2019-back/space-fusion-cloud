package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BPackageData;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wang
 * @since 2023-03-17
 */
public interface BPackageDataMapper extends BaseMapper<BPackageData> {


    void clearChildTable(Long id);

    void createChildTable(Long id);
}
