package com.ht.cloud.controller;

import com.ht.cloud.model.dto.QueryDayTotalDto;
import com.ht.cloud.model.dto.QueryTotalDto;
import com.ht.cloud.model.vo.total.ShipReceiveTotalVo;
import com.ht.cloud.service.IBAisTotalService;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 解析统计
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */
@RestController
@RequestMapping("/aisTotal")
public class BAisTotalController {

    @Autowired
    private IBAisTotalService totalService;

    /**
     * 按天聚合
     *
     * @param totalDto
     * @return
     */
    @PostMapping("calcTotal")
    public CommonResponse<ShipReceiveTotalVo> calcTotal(@RequestBody @Valid QueryTotalDto totalDto) {
        return CommonResponse.success(totalService.calcTotal(totalDto));
    }

    /**
     * 按文件统计聚合
     *
     * @param dayTotalDto
     * @return
     */

    @PostMapping("calcFileTotal")
    public CommonResponse<ShipReceiveTotalVo> calcFileTotal(@RequestBody @Valid QueryDayTotalDto dayTotalDto) {
        return CommonResponse.success(totalService.calcFileTotal(dayTotalDto));
    }


    /**
     * 按消息统计聚合
     *
     * @param dayTotalDto
     * @return
     */

    @PostMapping("calcMsgTotal")
    public CommonResponse<ShipReceiveTotalVo> calcMsgTotal(@RequestBody @Valid QueryDayTotalDto dayTotalDto) {
        return CommonResponse.success(totalService.calcMsgTotal(dayTotalDto));
    }

}
