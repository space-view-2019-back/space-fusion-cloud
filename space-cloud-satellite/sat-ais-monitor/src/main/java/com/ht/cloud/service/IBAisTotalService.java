package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.QueryDayTotalDto;
import com.ht.cloud.model.dto.QueryTotalDto;
import com.ht.cloud.model.entity.BAisTotal;
import com.ht.cloud.model.vo.total.ShipReceiveTotalVo;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */

public interface IBAisTotalService extends IService<BAisTotal> {

    ShipReceiveTotalVo calcTotal(QueryTotalDto totalDto);

    ShipReceiveTotalVo calcFileTotal(QueryDayTotalDto dayTotalDto);

    ShipReceiveTotalVo calcMsgTotal(QueryDayTotalDto dayTotalDto);
}
