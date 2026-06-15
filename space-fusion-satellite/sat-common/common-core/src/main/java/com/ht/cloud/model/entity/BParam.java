package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.ParamTypeEnum;
import com.ht.cloud.model.enums.ProcIdTypeEnum;
import com.ht.cloud.model.enums.TelemetryCategoryTypeEnum;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.StrUtil;
import lombok.Data;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2020-06-18
 */
@Data
public class BParam implements Serializable, Cloneable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 参数代号
     */
    private String paraCode;

    /**
     * 参数名
     */
    private String paraName;

    /**
     * 字节长度
     */
    private Integer paraLen;

    /**
     * 字节偏移量
     */
    private Integer paraOffset;

    /**
     * 掩码
     */
    private String paraMask;

    /**
     * 掩码
     */
    @TableField(exist = false)
    private byte[] paraMaskBytes;

    /**
     * 处理描述
     */
    private String procDesc;

    /**
     * 处理方法（放在procDesc之后等待其先初始化）
     */
    private ProcIdTypeEnum procId;

    /**
     * 更新周期(毫秒值)
     */
    private Integer updateTime;

    /**
     * 单位
     */
    private String paraUnit;

    /**
     * 最小值
     */
    private Double minValue;

    /**
     * 最大值
     */
    private Double maxValue;

    /**
     * 参数所属卫星id
     */
    private Long satelliteId;

    /**
     * 健康状态判读时是否与上一圈比较
     */
    private Boolean isCompareWithPrevious;

    /**
     * 遥测包id，对应b_package表id
     */
    private Long pkgId;

    /**
     * 参数类型
     */
    private ParamTypeEnum paramType;

    /**
     * 归类类型（1：遥测；2：数传；3：自定义；）
     */
    private TelemetryCategoryTypeEnum categoryType;

    /*============ 参数解析 ==============*/

    /**
     * 对应掩码字节起始位置
     */
    @TableField(exist = false)
    private Integer bitStart;

    /**
     * 对应掩码字节结束地址
     */
    @TableField(exist = false)
    private Integer bitEnd;

    /**
     * 掩码后字节右移位数，适用于掩码为0xFF0000类型
     */
    @TableField(exist = false)
    private Integer maskedRightShiftNum;

    /**
     * 描述类型键值对存储（用于描述类型遥测解析，在CacheService中被初始化）
     */
    @TableField(exist = false)
    private Map<Long, String> descriptionMap;

    /**
     * 参数是否与掩码值相与（掩码值全为F时无需与掩码值相与）
     */
    @TableField(exist = false)
    private Boolean needMask = true;

    /**
     * 函数类型参数解析方式
     */
    @TableField(exist = false)
    private FunctionConfig functionConfig;


    /*============参数同步==============*/
    /**
     * 参数的温度解析规则
     */
    @TableField(exist = false)
    private BTemperature temperature;

    /**
     * 参数的曲线解析规则
     */
    @TableField(exist = false)
    private BCurve curve;

    /**
     * 函数类型参数解析方式
     */
    @Data
    public static class FunctionConfig {
        /**
         * 参数处理类名称
         */
        private String functionClass;

        /**
         * 参数处理方法名
         */
        private String functionName;

        /**
         * 通过反射进行函数调用
         */
        public Class createHandlerClass() {

            return null;
        }

        public Double invoke() {
            return null;
        }
    }

    public String showCode() {
        if (StrUtil.isEmpty(paraName)) {
            return paraCode;
        }
        return paraCode + "_" + paraName;
    }

    public void setParaMask(String paraMask) {
        this.paraMask = paraMask = paraMask.toUpperCase();
        if (StrUtil.isBlank(paraMask)) {
            return;
        }
        this.paraMask = paraMask = paraMask.replace("0X", "");

        // 设置bitStart与bitEnd
        String maskBin = HexUtil.hex2Bin(paraMask);
        this.setBitStart(maskBin.indexOf("1"));
        this.setBitEnd(maskBin.lastIndexOf("1") + 1);

        // 计算maskedRightShiftNum
        this.maskedRightShiftNum = (this.getParaLen() << 3) - this.getBitEnd();

        // 判断是否需要进行掩码操作
        if (StrUtil.isAllCharsEqual(paraMask, 'F')) {
            this.setNeedMask(false);
            return;
        }

        // 生成paraMaskBytes，已在CacheManager的fixParamMask确保掩码值字节数与参数源码截取字节数一致
        this.paraMaskBytes = HexUtil.hexToBytes(paraMask);
    }

    public void setParaUnit(String paraUnit) {
        this.paraUnit = StrUtil.isBlank(paraUnit) ? "" : StrUtil.trim(paraUnit);
    }

    public String fixGroup() {
        return String.format("%s_%s_%s_%s", paraLen, paraOffset, paraMask, paraName);
    }

    public  Map<Integer, String> procDescMap() {
        Map<Integer, String> map = new HashMap<>();
        if (StrUtil.isBlank(procDesc)) {
            return map;
        }
        String[] items = procDesc.split("\\|");
        for (String item : items) {
            String[] arr = item.split("-", 2);
            if (arr.length == 2) {
                map.put(Integer.valueOf(arr[0]), item);
            }
        }
        return map;
    }


}
