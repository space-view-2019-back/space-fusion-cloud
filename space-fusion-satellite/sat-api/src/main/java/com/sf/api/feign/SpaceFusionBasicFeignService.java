package com.sf.api.feign;


import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.websocket.SendWebSocketMessage;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;


@FeignClient("space-fusion-basic")
public interface SpaceFusionBasicFeignService {

    /**
     * 用户映射集合
     *
     * @return
     */
    @GetMapping("/user/getBasicInfo")
    CommonResponse<Map<Long, UserBasicInfoVo>> userBasicMap();    /**

     /**
     * 用户映射集合
     *
     * @return
     */
    @GetMapping("/user/getBasicInfoAll")
    CommonResponse<Map<Long, UserBasicInfoVo>> basicInfoAll();

    /**
     * 用户映射集合(含手机号)
     *
     * @return
     */
    @GetMapping("/user/getBasicMobileInfo")
    CommonResponse<Map<Long, UserBasicInfoVo>> getBasicMobileInfo();

    /**
     * 推送socket消息
     *
     * @return
     */
    @GetMapping("/user/pushSocketMsg")
    CommonResponse<String> pushSocketMsg(@RequestBody @Valid SendWebSocketMessage sendWebSocketMessage);

}
