package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.QuerySateFormationDto;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.model.vo.SateFormationVo;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2022-09-02
 */
public interface IBTleService extends IService<BTle> {

    SateFormationVo sateFormation(QuerySateFormationDto sateFormationDto);
}
