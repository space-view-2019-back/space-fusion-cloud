package com.sf.biz.service;

import com.sf.biz.model.bo.DiffJsonData;
import com.sf.biz.model.entity.RDataProcess;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.enums.DataProcessTypeEnum;
import com.sf.biz.model.enums.OperationTypeEnum;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.vo.process.SfProcessNodeVo;

import java.util.List;
import java.util.Map;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-10-20
 */
public interface IRDataProcessService extends IService<RDataProcess> {

    void generateCallBack(DataProcessTypeEnum processTypeEnum, OperationTypeEnum operationType,
                          LoginUserInfo loginUserInfo, Long dataId, Long reqId, Object cacheData,
                          Map<Long, DiffJsonData> diffJsonDataMap,
                          Map<String, String> cardInfoMap, List<SfProcessNodeVo> nodeVos);

    void validProcess(Long requestId);
}
