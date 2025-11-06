package com.sf.biz.model.entity;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.sf.biz.model.bo.DiffJsonData;
import com.sf.biz.model.enums.DataVersionEnum;
import com.sf.biz.model.enums.DataVersionHandleEnum;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-10-21
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@TableName("b_data_version")
public class BDataVersion implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    private Long id;

    /**
     * 版本类型
     */
    private DataVersionEnum versionType;

    /**
     * 数据ID
     */
    private Long dataId;

    /**
     * 版本数据（JSON）
     */
    private String versionData;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 改变数据（JSON）
     */
    private String changeData;

    /**
     * 处理类型（1数据变动，2审批回退）
     */
    private DataVersionHandleEnum  handleType;

    /**
     * 请求ID
     */
    private  Long requestId;

    public static BDataVersion createVersionEty(Long versionId, Long requestId, DataVersionEnum dataVersionEnum, Long dataId, Object object,LoginUserInfo loginInfo){
        Long userId = null;
        if(ObjectUtil.isNotNull(loginInfo)){
            userId = loginInfo.getUserId();
        }
        return createVersionEty(versionId,requestId,dataVersionEnum,dataId,object,userId);
    }

    public static BDataVersion createVersionEty(Long versionId, Long requestId, DataVersionEnum dataVersionEnum, Long dataId, Object object,Long userId){
        BDataVersion dataVersion = new BDataVersion();
        dataVersion.setId(versionId);
        dataVersion.setRequestId(requestId);
        dataVersion.setDataId(dataId);
        dataVersion.setVersionType(dataVersionEnum);
        dataVersion.setVersionData(JacksonUtil.toJsonString(object));
        dataVersion.setChangeData(JacksonUtil.toJsonString(DiffJsonData.makeCreate()));
        dataVersion.setCreatedBy(userId);
        dataVersion.setCreatedAt(LocalDateTime.now());
        dataVersion.setHandleType(DataVersionHandleEnum.DATA_UPDATE);
        return dataVersion;
    }

    public static BDataVersion createVersionEty(Object object, Long versionId, DataVersionEnum dataVersionEnum, Long dataId){
        BDataVersion dataVersion = new BDataVersion();
        dataVersion.setId(versionId);
        dataVersion.setDataId(dataId);
        dataVersion.setVersionType(dataVersionEnum);
        dataVersion.setVersionData(StrUtil.EMPTY_JSON);
        dataVersion.setCreatedAt(LocalDateTime.now());
        dataVersion.setVersionData(JacksonUtil.toJsonString(object));
        dataVersion.setChangeData(JacksonUtil.toJsonString(DiffJsonData.makeCreate()));
        dataVersion.setHandleType(DataVersionHandleEnum.DATA_UPDATE);
        return dataVersion;
    }

    public static BDataVersion updateVersionEty(Long versionId, Long requestId, DataVersionEnum dataVersionEnum, Long dataId, Object objData, DiffJsonData diffJsonData, LoginUserInfo loginInfo){
         BDataVersion dataVersion = new BDataVersion();
         dataVersion.setId(versionId);
         dataVersion.setRequestId(requestId);
         dataVersion.setDataId(dataId);
         dataVersion.setVersionType(dataVersionEnum);
         dataVersion.setVersionData(JacksonUtil.toJsonString(objData));
         dataVersion.setChangeData(JacksonUtil.toJsonString(diffJsonData));
         dataVersion.setCreatedBy(loginInfo.getUserId());
         dataVersion.setCreatedAt(LocalDateTime.now());
         dataVersion.setHandleType(DataVersionHandleEnum.DATA_UPDATE);
         return dataVersion;
    }

    public static BDataVersion removeVersionEntity(Long versionId, Long requestId, DataVersionEnum dataVersionEnum, Long dataId, Object objData,LoginUserInfo loginInfo){
        BDataVersion dataVersion = new BDataVersion();
        dataVersion.setId(versionId);
        dataVersion.setRequestId(requestId);
        dataVersion.setDataId(dataId);
        dataVersion.setVersionType(dataVersionEnum);
        dataVersion.setVersionData(JacksonUtil.toJsonString(objData));
        dataVersion.setChangeData(JacksonUtil.toJsonString(DiffJsonData.makeDelete()));
        dataVersion.setCreatedBy(loginInfo.getUserId());
        dataVersion.setCreatedAt(LocalDateTime.now());
        dataVersion.setHandleType(DataVersionHandleEnum.DATA_UPDATE);
        return dataVersion;
    }

}
