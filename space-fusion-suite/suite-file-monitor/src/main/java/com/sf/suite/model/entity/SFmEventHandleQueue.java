package com.sf.suite.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;

import com.sf.suite.model.dto.FileHandleEventDTO;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-09-12
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("s_fm_event_handle_queue")
public class SFmEventHandleQueue implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 待处理JSON
     */
    private String handleJson;

    @TableField(exist = false)
    private FileHandleEventDTO eventDTO;

    public SFmEventHandleQueue(String handleJson) {
        this.id = IdUtil.getSnowflakeNextId();
        this.handleJson = handleJson;
    }

    public SFmHandleFileLogs toLog(RFmComputerUser fmComputerUser) {
        SFmHandleFileLogs sfmHandleFileLogs = new SFmHandleFileLogs(eventDTO.getFileInfo());
        sfmHandleFileLogs.setComputerUserId(fmComputerUser.getId());
        return sfmHandleFileLogs;
    }
}
