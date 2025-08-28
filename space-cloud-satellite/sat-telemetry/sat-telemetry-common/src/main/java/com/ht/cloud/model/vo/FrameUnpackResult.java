package com.ht.cloud.model.vo;

import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.entity.BPackageData;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 遥测帧解析结果
 * @author: JiachengLai
 * @create: 2023-06-07
 **/

@Data
@AllArgsConstructor
public class FrameUnpackResult {
    private BFrameData frameData;
    private List<BPackageData> packageDataList;
}
