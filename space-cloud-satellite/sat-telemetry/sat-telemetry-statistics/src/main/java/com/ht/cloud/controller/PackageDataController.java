package com.ht.cloud.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.packages.QueryPackagePageDTO;
import com.ht.cloud.model.vo.packages.ShowPackageVo;
import com.ht.cloud.service.ITDBPackageDataService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


/**
 *
 */
@SatPermission(apiDesc = "遥测包接口")
@Slf4j
@RestController
@RequestMapping("/packageData")
public class PackageDataController {


    @Autowired
    private ITDBPackageDataService packageDataService;

    /**
     * 查询遥测帧数据包。
     * <p>
     * 根据提供的查询条件，分页查询遥测帧数据包并返回结果。系统会使用查询条件进行数据过滤，返回符合条件的遥测数据包信息。
     * </p>
     *
     * @param query 查询条件，包括分页信息及其它过滤条件
     * @return 返回包含遥测数据包列表的分页结果响应对象
     */

    @SatPermission(apiDesc = "遥测包数据查询", satellite = false,type = ApiTypeEnum.WHITE_API)
    @PostMapping("/listPage")
    public CommonResponse<Page<ShowPackageVo>> listPage(@Valid @RequestBody QueryPackagePageDTO query) {
        return CommonResponse.success(packageDataService.listPage(query));
    }

}
