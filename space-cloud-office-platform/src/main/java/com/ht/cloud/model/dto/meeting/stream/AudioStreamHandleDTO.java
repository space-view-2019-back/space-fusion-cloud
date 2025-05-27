package com.ht.cloud.model.dto.meeting.stream;

import com.sf.core.utils.Base64Util;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Base64;


@Slf4j
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AudioStreamHandleDTO {


    /**
     * 用户Id
     */
    private String id;

    /**
     * 数据
     */
    private String data;

    /**
     * 标识
     *
     * mark = 0: 根据ID新起解析线程，添加到缓存Map
     * mark = 1: 根据ID从缓存Map取出线程进行数据写入
     * mark = -1: 根据ID从缓存Map取出线程并移除
     */
    private Integer  mark;

    public String toJson() {
        return JacksonUtil.toJsonString(this);
    }

    public AudioStreamHandleDTO(String id,byte[] bytes,Integer mark) {
        if(null != bytes){
            this.data = Base64.getEncoder().encodeToString(bytes);
        }
        this.id = id;
        this.mark = mark;
    }

    public static String makeStart(String id){
        return new AudioStreamHandleDTO(id,new byte[]{1},0).toJson();
    }

    public static String makeProcess(String id,byte[] bytes){
        return new AudioStreamHandleDTO(id,bytes,1).toJson();
    }

    public static String makeEnd(String id){
        return new AudioStreamHandleDTO(id,new byte[]{1},-1).toJson();
    }
}
