package com.ht.cloud.forest.impl;

import com.dtflys.forest.annotation.*;
import com.ht.cloud.forest.entity.dto.SpaceTrackLoginDTO;
import com.ht.cloud.forest.interceptor.CookieInterceptor;

import java.util.List;
import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description: 两行数爬取请求客户端
 * @author: JiachengLai
 * @create: 2024-03-08
 **/
//@Retry(maxRetryCount = "3", maxRetryInterval = "3000")
@BaseRequest(interceptor = CookieInterceptor.class)
public interface TleClient {

    /**
     * 从Celestrak爬取卫星两行数据
     */
    @Get("https://celestrak.com/NORAD/elements/gp.php?FORMAT=TLE&CATNR={catId}")
    String crawlFromCelestrak(@Var("catId") String catId);

    /**
     * 登录SpaceTrack
     */
    @Post("https://www.space-track.org/ajaxauth/login")
    String loginSpaceTrack(@Body SpaceTrackLoginDTO loginDTO);

    /**
     * 从SpaceTrack爬取卫星两行数据
     */
    @Get("https://www.space-track.org/basicspacedata/query/class/gp/NORAD_CAT_ID/{catIdArr}/predicates/OBJECT_NAME,TLE_LINE1,TLE_LINE2/")
    List<Map<String, String>> crawlFromSpaceTrack(@Var("catIdArr") String catIdArrStr);
}
