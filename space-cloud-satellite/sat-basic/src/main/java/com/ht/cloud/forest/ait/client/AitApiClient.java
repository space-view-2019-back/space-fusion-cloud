package com.ht.cloud.forest.ait.client;

import com.dtflys.forest.annotation.*;
import com.ht.cloud.forest.ait.model.request.TelemetryParamQueryRequest;
import com.ht.cloud.forest.ait.model.response.AuthSatellitePackageResponse;
import com.ht.cloud.forest.ait.model.response.AuthSatelliteParamResponse;
import com.ht.cloud.forest.ait.model.response.AuthSatelliteResponse;
import com.ht.cloud.forest.ait.model.response.ParamQueryResponse;
import com.sf.core.utils.Base64Util;

/**
 * @description: OpenAI兼容聊天补全API客户端
 */
@BaseRequest(
    baseURL = "${aitBaseUrl}",
    headers = {
        "Content-Type: application/json",
        "sailmi-auth: ${aitHearAuth}"
    }
)
public interface AitApiClient {

    /**
     * 获取授权卫星列表
     */
    @Get("/ipa/service/groupDetail/getInfoByIsChecked/1/8618772755041509376")
    AuthSatelliteResponse getSatelliteList();

    /**
     * 获取卫星遥测包
     */
    @Get("/ipa/service/bParaClass/getInfoByStyleId/{styleId}")
    AuthSatellitePackageResponse getSatellitePackageList(@Var("styleId") String styleId);

    /**
     * 获取卫星包下参数
     */
    @Get("/ipa/service/bParam/getBParamByParaClassGuid/{styleId}/{packageId}/{satelliteId}")
    AuthSatelliteParamResponse getSatelliteParamList(
            @Var("styleId") String styleId,
            @Var("packageId") String packageId,
            @Var("satelliteId") String satelliteId
    );

    /**
     * 历史遥测查询
     */
    @Post("/inquire_api/param/list")
    ParamQueryResponse getSatelliteParamDataList(
            @JSONBody TelemetryParamQueryRequest request
    );

}