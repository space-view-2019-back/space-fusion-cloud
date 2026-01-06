package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.service.IGBathService;
import com.ht.cloud.service.IGSateliteService;
import com.ht.cloud.service.IGStyleService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.VueSelectVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author wh
 * @since 2025-11-10
 */
@SatPermission(apiDesc = "AIT卫星")
@RestController
@RequestMapping("/satelite")
public class SateliteController {

    @Autowired
    private IGStyleService styleService;

    @Autowired
    private IGBathService bathService;

    @Autowired
    private IGSateliteService sateliteService;

    /**
     * 卫星授权分组信息
     * @return
     */

    @SatPermission(apiDesc = "卫星授权分组信息")
    @GetMapping(value = "/queryAuthedSatellite")
    public CommonResponse<List<VueSelectVO>> queryAuthedSatellite() {
        // 获取所有样式 G_STYLE
        var styleList = styleService.lambdaQuery().list();
        // 构建STYLE层级
        List<VueSelectVO> result = new ArrayList<>();
        if (styleList != null && !styleList.isEmpty()) {
            // 查询所有批次
            var bathList = bathService.lambdaQuery().list();
            // 查询所有卫星
            var sateliteList = sateliteService.lambdaQuery().list();

            for (var style : styleList) {
                VueSelectVO styleNode = new VueSelectVO(style.getStyleName(),style.getStyleGuid());
                styleNode.setLabel(style.getStyleName());
                List<VueSelectVO> styleSat = new ArrayList<>();
                for (var sat : sateliteList) {
                    if (style.getStyleGuid().equals(sat.getParentGuid())) {
//                        VueSelectVO satNode = new VueSelectVO(sat.getSateliteName(),sat.getSateliteSerialnum());
                        VueSelectVO satNode = new VueSelectVO(sat.getSateliteName(),sat.getSateliteGuid());
                        styleSat.add(satNode);
                    }
                }
                if(CollectionUtil.isNotEmpty(styleSat)){
                    styleNode.setChildren(styleSat);
                }

                // 获取属于当前STYLE_GUID的所有批次
                List<VueSelectVO> bathChildren = new ArrayList<>();
                for (var bath : bathList) {
                    if (style.getStyleGuid().equals(bath.getStyleGuid())) {
                        VueSelectVO bathNode = new VueSelectVO(bath.getBathName(),bath.getBathGuid());
                        // 获取属于当前BATH_GUID的所有卫星
                        List<VueSelectVO> sateliteChildren = new ArrayList<>();
                        for (var sat : sateliteList) {
                            if (bath.getBathGuid().equals(sat.getParentGuid())) {
                                VueSelectVO satNode = new VueSelectVO(sat.getSateliteName(),sat.getSateliteGuid());
//                                VueSelectVO satNode = new VueSelectVO(sat.getSateliteName(),sat.getSateliteGuid());
                                sateliteChildren.add(satNode);
                            }
                        }
                        if (!sateliteChildren.isEmpty()) {
                            bathNode.setChildren(sateliteChildren);
                        }
                        bathChildren.add(bathNode);
                    }
                }
                if (!bathChildren.isEmpty()) {
                    styleNode.setChildren(bathChildren);
                }
                result.add(styleNode);
            }
        }
        return CommonResponse.success(result);
    }

}
