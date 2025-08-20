package com.sf.basic.service.feign;


import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.dto.rag.AddNewRagAssistantDTO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


@FeignClient("space-cloud-office-platform")
public interface SpaceFusionOfficePlatformFeignService {

    /**
     * 新用户新增助手
     * @return
     */
    @PostMapping("/ragUserChatAssistant/addNewRagAssistant")
    CommonResponse<?> addNewRagAssistant(@RequestParam("name") String name, @RequestParam("userId") Long userId);

    @PostMapping("/ragUserChatAssistant/addNewRagAssistantList")
    CommonResponse<?> addNewRagAssistantList(@RequestBody List<AddNewRagAssistantDTO> list);
}
