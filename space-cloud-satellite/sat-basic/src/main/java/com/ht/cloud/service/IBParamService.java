package com.ht.cloud.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.vo.param.HandleParamVo;
import com.sf.core.model.bo.permission.PermissionHandleDto;
import com.sf.core.model.vo.VueBigSelectVO;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-09
 */
public interface IBParamService extends IService<BParam> {
    IPage<BParam> queryBySatellites(Page<BParam> page, List<Long> satelliteIds);


    VueBigSelectVO getParamVo(Long dataId);

    void appendSatelliteParamPermission(PermissionHandleDto permissionHandleDto, Long dataId);

    VueBigSelectVO appendPackagePermission(PermissionHandleDto permissionHandleDto, Long dataId);

    List<HandleParamVo> getHandleParamList(Long pkgId);

    void batchUpdateParams(List<HandleParamVo> handleParamVoList);
}
