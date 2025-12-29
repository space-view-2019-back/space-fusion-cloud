# JT/T 808 注解式解析器 - 快速开始

## 🎯 一分钟上手

### 传统方式 vs 注解方式

#### ❌ 传统方式：100+行代码

```java
LocationInfo locationInfo = new LocationInfo();
int offset = 0;

// 手动读取每个字段
long alarmFlag = readDWord(body, offset);
locationInfo.setAlarmFlag(alarmFlag);
offset += 4;

long status = readDWord(body, offset);
locationInfo.setStatus(status);
offset += 4;

// ... 还要继续20多个字段
// ... 还要手动解析位字段
locationInfo.setAccOn((status & 0x01) == 1);
// ...
```

#### ✅ 注解方式：1行代码

```java
Msg0200LocationInfo locationInfo = ByteFieldParser.parse(body, Msg0200LocationInfo.class);
```

## 📦 核心组件

### 1. 注解

- `@ByteField` - 标记字节字段
- `@BitField` - 标记位字段

### 2. 解析器

- `ByteFieldParser` - 通用字节解析器

### 3. DTO类

- `Msg0200LocationInfo` - 位置信息汇报
- `Msg0100TerminalRegister` - 终端注册
- `Msg0102TerminalAuth` - 终端鉴权

## 🚀 快速示例

### 定义DTO

```java
@Data
public class Msg0200LocationInfo {
    
    // 字节字段
    @ByteField(offset = 0, type = DataType.DWORD)
    private long alarmFlag;
    
    @ByteField(offset = 4, type = DataType.DWORD)
    private long status;
    
    @ByteField(offset = 8, type = DataType.DWORD, scale = 1000000.0)
    private double latitude;  // 自动÷1000000
    
    @ByteField(offset = 18, type = DataType.WORD, scale = 10.0)
    private double speed;     // 自动÷10
    
    @ByteField(offset = 22, type = DataType.BCD, length = 6)
    private String time;      // BCD自动转时间字符串
    
    // 位字段（从status提取）
    @BitField(sourceField = "status", bitOffset = 0)
    private boolean accOn;
    
    @BitField(sourceField = "alarmFlag", bitOffset = 0)
    private boolean emergencyAlarm;
}
```

### 使用解析器

```java
// 解析消息体
Msg0200LocationInfo info = ByteFieldParser.parse(body, Msg0200LocationInfo.class);

// 直接使用
log.info("位置: {}, {}", info.getLatitude(), info.getLongitude());
log.info("速度: {}km/h", info.getSpeed());
log.info("ACC: {}", info.isAccOn() ? "开" : "关");

if (info.isEmergencyAlarm()) {
    // 紧急报警处理
}
```

## 📊 对比优势

| 特性 | 传统方式 | 注解方式 |
|------|---------|---------|
| 代码量 | 100+ 行 | 1 行 + DTO定义 |
| 可读性 | ⭐⭐ | ⭐⭐⭐⭐⭐ |
| 维护性 | ⭐⭐ | ⭐⭐⭐⭐⭐ |
| 扩展性 | ⭐⭐ | ⭐⭐⭐⭐⭐ |
| 错误率 | 易错 | 不易错 |

## 📚 已实现的消息类型

- ✅ **0x0200** - 位置信息汇报（已集成）
- ✅ **0x0100** - 终端注册（DTO已定义）
- ✅ **0x0102** - 终端鉴权（DTO已定义）

## 🔧 集成到现有代码

LocationInfoHandler 已经升级使用注解解析：

```java
@Override
public Object parseMessageBody(byte[] body, GpsDataParser.GpsData gpsData) {
    // 新方式：使用注解解析器
    Msg0200LocationInfo locationInfo = ByteFieldParser.parse(body, Msg0200LocationInfo.class);
    
    // 解析附加信息（动态长度，仍使用原方式）
    if (body.length > 28) {
        List<AdditionalInfo> additionalInfoList = parseAdditionalInfo(body, 28);
        locationInfo.setAdditionalInfoList(additionalInfoList);
    }
    
    return locationInfo;
}
```

## 📖 详细文档

查看完整使用文档：
- [ANNOTATION_PARSER_USAGE.md](./ANNOTATION_PARSER_USAGE.md) - 详细使用指南
- [ByteFieldParserTest.java](./src/test/java/com/ht/cloud/netty/parser/ByteFieldParserTest.java) - 测试示例

## 🎨 扩展新消息类型

只需三步：

1. **定义DTO** - 使用注解标记字段
2. **调用解析器** - 一行代码解析
3. **使用数据** - 直接访问字段

```java
// 1. 定义DTO
@Data
public class Msg0801MultimediaUpload {
    @ByteField(offset = 0, type = DataType.DWORD)
    private long mediaId;
    
    @ByteField(offset = 4, type = DataType.BYTE)
    private int mediaType;
}

// 2. 解析
Msg0801MultimediaUpload upload = ByteFieldParser.parse(body, Msg0801MultimediaUpload.class);

// 3. 使用
log.info("多媒体ID: {}, 类型: {}", upload.getMediaId(), upload.getMediaType());
```

## ✨ 特性亮点

- ✅ 支持所有 JT/T 808 数据类型（BYTE/WORD/DWORD/BCD/STRING）
- ✅ 支持位字段自动提取（报警位、状态位）
- ✅ 支持缩放因子（速度÷10、经纬度÷1000000）
- ✅ 支持大端序（协议标准）
- ✅ 支持必需字段校验
- ✅ 完整的日志输出
- ✅ 单元测试覆盖

## 🎉 开始使用

现在就可以使用注解方式解析 JT/T 808 消息了！

LocationInfoHandler 已经完成升级，代码量从100+行减少到10行。

尝试发送一个 0x0200 位置信息报文，看看新的解析方式吧！

