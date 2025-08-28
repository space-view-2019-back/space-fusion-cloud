package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.auth.QueryAuthRangeDto;
import com.ht.cloud.model.entity.RAuthRange;
import com.ht.cloud.model.vo.auth.AuthRangeVo;
import com.sf.core.model.vo.VueSelectVO;
import jakarta.validation.Valid;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-11-14
 */
public interface IRAuthRangeService extends IService<RAuthRange> {

    List<VueSelectVO> queryEditList(QueryAuthRangeDto authRangeDto, Long loginId);

    List<AuthRangeVo> queryList(@Valid QueryAuthRangeDto authRangeDto, Long loginId);
}
