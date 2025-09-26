package com.ht.cloud.controller;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.ModelInfoDTO;
import com.ht.cloud.model.dto.QueryModelPage;
import com.ht.cloud.model.entity.BModel;
import com.ht.cloud.service.IBAssessmentPlansService;
import com.ht.cloud.service.IBModelService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 型号相关接口
 */
@Slf4j
@RestController
@RequestMapping("/model")
@SatPermission(apiDesc = "型号相关接口")
public class ModelController {

    @Autowired
    private IBModelService modelService;


    @Autowired
    private IBAssessmentPlansService assessmentPlansService;
    /**
     * 保存基本信息
     * @param dataInfo
     * @return
     */
    @SatPermission(apiDesc = "保存基本信息")
    @PostMapping("/saveBasicInfo")
    public CommonResponse<String> saveBasicInfo(@Valid @RequestBody ModelInfoDTO dataInfo) {
        Map<String,Long> nameMap = getModelCodeMap();
        BModel model = dataInfo.transEty(SpaceFusionStpUtil.getLoginId());
        Long cacheId =  nameMap.get(dataInfo.getCode());

        if(ObjectUtil.isNotNull(cacheId) && !cacheId.equals(model.getId())){
            return CommonResponse.error("存在重复的型号代号 "+dataInfo.getCode());
        }

        modelService.saveOrUpdate(model);
        return CommonResponse.success();
    }

    /**
     * 型号下拉列表
     * @return
     */
    @SatPermission(apiDesc = "型号下拉列表")
    @PostMapping("/getModelNameSelect")
    public CommonResponse<List<VueSelectVO>> getModelNameSelect(){
        return CommonResponse.success(transMapToSelect(getModelCodeMap()));
    }

    public Map<String,Long> getModelCodeMap(){
        return modelService.modelCodeMap();
    }

    private List<VueSelectVO> transMapToSelect(Map<String,Long> dataMap){
        List<VueSelectVO> nameList = new ArrayList<>();
        dataMap.forEach((key,value)->{
            nameList.add(new VueSelectVO(key,value));
        });
        return nameList;
    }

    /**
     * 删除型号信息
     * @param modelId
     * @return
     */
    @SatPermission(apiDesc = "删除型号信息")
    @PostMapping("/remove")
    public CommonResponse<?> remove(@RequestParam Long modelId){
       boolean success =  modelService.lambdaUpdate()
                .eq(BModel::getId,modelId)
                .set(BModel::getDelFlag, DeleteFlagEnum.REMOVE)
                .update();
        if(!success){
           return CommonResponse.errorID();
        }
        return CommonResponse.success();
    }


    /**
     * 查询型号列表
     * @param query
     * @return
     */
    @SatPermission(apiDesc = "查询型号列表")
    @PostMapping("/list")
    public CommonResponse<List<BModel>> list(@Valid @RequestBody QueryModelPage query) {
        return CommonResponse.success(modelService.listPage(query));
    }

}
