# JT/T 808 注解式解析器使用指南

## 概述

本系统实现了基于注解的字节流解析方案，用于 JT/T 808、JT/T 794 等协议的消息解析。通过 `@ByteField` 和 `@BitField` 注解，将原来100+行的手动解析代码简化为声明式的DTO定义。

## 核心组件

### 1. 注解类

#### @ByteField - 字节字段注解

用于标记DTO字段对应的字节偏移量和数据类型。

```java
@ByteField(
    offset = 0,              // 字节偏移量（必填）
    type = DataType.DWORD,   // 数据类型（必填）
    length = 0,              // 字段长度（STRING/BCD/BYTES类型必填）
    scale = 1.0,             // 缩放因子（数值类型可选）
    description = "",        // 字段描述（可选）
    required = false         // 是否必需（可选）
)
```

支持的数据类型：
- `BYTE` - 1字节无符号整数
- `WORD` - 2字节无符号整数（大端序）
- `DWORD` - 4字节无符号整数（大端序）
- `BCD` - BCD编码（如时间）
- `STRING` - 字符串
- `BYTES` - 原始字节数组

#### @BitField - 位字段注解

用于从数值字段的指定位提取布尔值。

```java
@BitField(
    sourceField = "status",  // 源字段名称（必填）
    bitOffset = 0,           // 位偏移量（必填，从0开始）
    bitLength = 1,           // 位长度（可选，默认1）
    invert = false,          // 是否反转（可选）
    description = ""         // 描述信息（可选）
)
```

### 2. 解析器类

#### ByteFieldParser - 通用字节解析器

```java
// 基本用法
Msg0200LocationInfo dto = ByteFieldParser.parse(bytes, Msg0200LocationInfo.class);

// 指定字符编码（用于STRING类型）
Msg0200LocationInfo dto = ByteFieldParser.parse(bytes, Msg0200LocationInfo.class, Charset.forName("GBK"));
```

## 使用示例

### 示例1：位置信息汇报（0x0200）

#### 定义DTO

```java
@Data
public class Msg0200LocationInfo {
    
    // 基本字段
    @ByteField(offset = 0, type = DataType.DWORD, description = "报警标志")
    private long alarmFlag;
    
    @ByteField(offset = 4, type = DataType.DWORD, description = "状态")
    private long status;
    
    @ByteField(offset = 8, type = DataType.DWORD, scale = 1000000.0, description = "纬度")
    private double latitude;  // 原始值÷1000000
    
    @ByteField(offset = 12, type = DataType.DWORD, scale = 1000000.0, description = "经度")
    private double longitude; // 原始值÷1000000
    
    @ByteField(offset = 16, type = DataType.WORD, description = "高程")
    private int altitude;
    
    @ByteField(offset = 18, type = DataType.WORD, scale = 10.0, description = "速度")
    private double speed;     // 原始值÷10
    
    @ByteField(offset = 20, type = DataType.WORD, description = "方向")
    private int direction;
    
    @ByteField(offset = 22, type = DataType.BCD, length = 6, description = "时间")
    private String time;
    
    // 状态位字段（从status提取）
    @BitField(sourceField = "status", bitOffset = 0, description = "ACC状态")
    private boolean accOn;
    
    @BitField(sourceField = "status", bitOffset = 1, description = "定位状态")
    private boolean positioned;
    
    @BitField(sourceField = "status", bitOffset = 2, description = "南纬标志")
    private boolean southLatitude;
    
    // 报警位字段（从alarmFlag提取）
    @BitField(sourceField = "alarmFlag", bitOffset = 0, description = "紧急报警")
    private boolean emergencyAlarm;
    
    @BitField(sourceField = "alarmFlag", bitOffset = 1, description = "超速报警")
    private boolean overspeedAlarm;
}
```

#### 使用解析器

```java
@Override
public Object parseMessageBody(byte[] body, GpsDataParser.GpsData gpsData) {
    // 原来的方式：100+行手动解析代码
    // LocationInfo info = new LocationInfo();
    // int offset = 0;
    // long alarmFlag = readDWord(body, offset);
    // info.setAlarmFlag(alarmFlag);
    // offset += 4;
    // ... 继续20多个字段
    
    // 新方式：一行代码搞定！
    Msg0200LocationInfo locationInfo = ByteFieldParser.parse(body, Msg0200LocationInfo.class);
    
    if (locationInfo == null) {
        log.error("位置信息解析失败");
        return null;
    }
    
    // 可以直接使用解析好的数据
    log.info("位置: {}, {}, 速度: {}km/h", 
            locationInfo.getLatitude(), 
            locationInfo.getLongitude(),
            locationInfo.getSpeed());
    
    return locationInfo;
}
```

### 示例2：终端注册（0x0100）

```java
@Data
public class Msg0100TerminalRegister {
    
    @ByteField(offset = 0, type = DataType.WORD, description = "省域ID", required = true)
    private int provinceId;
    
    @ByteField(offset = 2, type = DataType.WORD, description = "市县域ID", required = true)
    private int cityId;
    
    @ByteField(offset = 4, type = DataType.STRING, length = 11, description = "制造商ID", required = true)
    private String manufacturerId;
    
    @ByteField(offset = 15, type = DataType.STRING, length = 30, description = "终端型号", required = true)
    private String terminalModel;
    
    @ByteField(offset = 45, type = DataType.STRING, length = 30, description = "终端ID", required = true)
    private String terminalId;
    
    @ByteField(offset = 75, type = DataType.BYTE, description = "车牌颜色", required = true)
    private int plateColor;
    
    @ByteField(offset = 76, type = DataType.STRING, length = 20, description = "车辆标识")
    private String vehicleId;
}

// 使用
Msg0100TerminalRegister register = ByteFieldParser.parse(body, Msg0100TerminalRegister.class);
log.info("终端注册: 制造商={}, 型号={}, 车牌={}", 
        register.getManufacturerId(),
        register.getTerminalModel(),
        register.getVehicleId());
```

### 示例3：完整的消息处理流程

```java
@Component
public class JT808MessageProcessor {
    
    public void processMessage(GpsDataParser.GpsData gpsData) {
        int messageId = gpsData.getMessageId();
        byte[] body = gpsData.getBody();
        
        switch (messageId) {
            case 0x0100: // 终端注册
                handleTerminalRegister(
                    ByteFieldParser.parse(body, Msg0100TerminalRegister.class)
                );
                break;
                
            case 0x0102: // 终端鉴权
                handleTerminalAuth(
                    ByteFieldParser.parse(body, Msg0102TerminalAuth.class)
                );
                break;
                
            case 0x0200: // 位置信息汇报
                handleLocationReport(
                    ByteFieldParser.parse(body, Msg0200LocationInfo.class)
                );
                break;
                
            default:
                log.warn("未知的消息类型: 0x{}", String.format("%04X", messageId));
        }
    }
    
    private void handleLocationReport(Msg0200LocationInfo info) {
        // 检查报警
        if (info.isEmergencyAlarm()) {
            log.error("紧急报警！设备位置: {}, {}", info.getLatitude(), info.getLongitude());
            // 发送告警通知
        }
        
        // 保存到数据库
        gpsDataService.save(info);
        
        // 缓存最新位置
        cacheService.cacheLocation(info.getDeviceId(), info.getLatitude(), info.getLongitude());
    }
}
```

## 优势对比

### 代码量对比

| 方式 | 位置信息解析代码行数 | 可读性 | 维护性 |
|------|---------------------|--------|--------|
| **传统方式** | 100+ 行 | ⭐⭐ | ⭐⭐ |
| **注解方式** | 50 行（DTO定义） + 1行（解析调用） | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ |

### 传统方式示例

```java
// 需要手动计算偏移量、读取字节、转换类型
LocationInfo locationInfo = new LocationInfo();
int offset = 0;

long alarmFlag = readDWord(body, offset);
locationInfo.setAlarmFlag(alarmFlag);
offset += 4;

long status = readDWord(body, offset);
locationInfo.setStatus(status);
offset += 4;

long latitudeRaw = readDWord(body, offset);
double latitude = latitudeRaw / 1000000.0;
locationInfo.setLatitude(latitude);
offset += 4;

// ... 继续20多个字段
// ... 还要手动解析位字段
locationInfo.setAccOn((status & 0x01) == 1);
locationInfo.setPositioned((status & 0x02) != 0);
// ...
```

### 注解方式示例

```java
// 一行代码，所有字段（包括位字段）自动解析
Msg0200LocationInfo locationInfo = ByteFieldParser.parse(body, Msg0200LocationInfo.class);
```

## 高级用法

### 1. 处理可变长度字段

```java
@Data
public class Msg0704BatchLocation {
    @ByteField(offset = 0, type = DataType.WORD, description = "数据项个数")
    private int itemCount;
    
    @ByteField(offset = 2, type = DataType.BYTE, description = "位置汇报数据类型")
    private int dataType;
    
    // 后续是多个位置信息项，需要循环解析
    // 这部分不适合用注解，仍使用手动方式
}

// 解析
Msg0704BatchLocation batch = ByteFieldParser.parse(body, Msg0704BatchLocation.class);
int offset = 3; // 头部3字节
for (int i = 0; i < batch.getItemCount(); i++) {
    // 解析每个位置项
    byte[] itemBytes = Arrays.copyOfRange(body, offset, offset + 28);
    Msg0200LocationInfo item = ByteFieldParser.parse(itemBytes, Msg0200LocationInfo.class);
    // 处理item...
    offset += 28;
}
```

### 2. 自定义字符编码

```java
// 使用GBK编码解析字符串字段
Msg0100TerminalRegister register = ByteFieldParser.parse(
    body, 
    Msg0100TerminalRegister.class, 
    Charset.forName("GBK")
);
```

### 3. 提取多位整数值

```java
// 从消息体属性提取加密方式（bit10-12，共3位）
int bodyProperties = 0x1C00;  // 二进制: 0001 1100 0000 0000
int encryptionType = ByteFieldParser.extractBitValue(bodyProperties, 10, 3);
// 结果: encryptionType = 7 (二进制: 111)
```

## 注意事项

### 1. 字段顺序

字段定义顺序不影响解析结果，解析器根据 `offset` 参数定位字段。

### 2. 位字段依赖

`@BitField` 注解的字段必须依赖已存在的 `@ByteField` 字段。

```java
// 正确
@ByteField(offset = 4, type = DataType.DWORD)
private long status;

@BitField(sourceField = "status", bitOffset = 0)
private boolean accOn;  // ✅

// 错误
@BitField(sourceField = "nonExistentField", bitOffset = 0)
private boolean accOn;  // ❌ 源字段不存在
```

### 3. 数据类型匹配

确保DTO字段类型与注解类型匹配：

```java
// 正确的类型匹配
@ByteField(offset = 0, type = DataType.BYTE)
private int value;      // ✅ BYTE -> int/Integer

@ByteField(offset = 0, type = DataType.WORD)
private int value;      // ✅ WORD -> int/Integer

@ByteField(offset = 0, type = DataType.DWORD)
private long value;     // ✅ DWORD -> long/Long

@ByteField(offset = 0, type = DataType.DWORD, scale = 10.0)
private double value;   // ✅ DWORD + scale -> double/Double

@ByteField(offset = 0, type = DataType.BCD, length = 6)
private String time;    // ✅ BCD -> String

// 错误的类型匹配
@ByteField(offset = 0, type = DataType.DWORD)
private String value;   // ❌ DWORD不能转为String
```

### 4. 必需字段

标记为 `required = true` 的字段解析失败时，整个解析会返回null。

```java
@ByteField(offset = 0, type = DataType.DWORD, required = true)
private long alarmFlag;  // 此字段解析失败会导致返回null
```

## 扩展新的消息类型

添加新消息类型只需三步：

1. 定义DTO类（使用注解）
2. 在Handler中调用解析器
3. 注册到消息分发器

```java
// 1. 定义DTO
@Data
public class Msg0801MultimediaDataUpload {
    @ByteField(offset = 0, type = DataType.DWORD, description = "多媒体ID")
    private long mediaId;
    
    @ByteField(offset = 4, type = DataType.BYTE, description = "多媒体类型")
    private int mediaType;
    
    @ByteField(offset = 5, type = DataType.BYTE, description = "多媒体格式")
    private int mediaFormat;
    
    @ByteField(offset = 6, type = DataType.BYTE, description = "事件项编码")
    private int eventCode;
    
    @ByteField(offset = 7, type = DataType.BYTE, description = "通道ID")
    private int channelId;
}

// 2. 创建Handler
public class MultimediaDataHandler implements MessageHandler {
    @Override
    public int getMessageId() {
        return 0x0801;
    }
    
    @Override
    public Object parseMessageBody(byte[] body, GpsDataParser.GpsData gpsData) {
        return ByteFieldParser.parse(body, Msg0801MultimediaDataUpload.class);
    }
}

// 3. 注册Handler（在MessageHandlerFactory中）
```

## 性能说明

- 解析器使用反射，首次解析会稍慢，后续解析性能接近手动解析
- 对于高性能要求场景，建议缓存DTO类的Field信息
- 对于10000次/秒以上的解析需求，建议使用字节码生成优化

## 总结

注解式解析方案的优势：

✅ **代码量减少80%** - 从100+行到1行  
✅ **可读性提升** - 字段定义即文档  
✅ **维护性提升** - 修改字段只需改注解  
✅ **扩展性提升** - 新消息类型快速添加  
✅ **类型安全** - 编译时检查  
✅ **协议对照** - DTO就是协议文档  

完美适配 JT/T 808、JT/T 794 等字节流协议！

