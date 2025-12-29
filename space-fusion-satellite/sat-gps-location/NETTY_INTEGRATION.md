# Netty与SpringBoot3集成使用说明

## 概述

本项目已将Netty成功集成到SpringBoot3中，实现了与Spring生态的无缝对接。Netty服务器会在SpringBoot应用启动时自动启动，并在应用关闭时优雅关闭。

## 主要特性

1. **自动启动**: Netty服务器随SpringBoot应用自动启动
2. **配置管理**: 通过application.yml统一管理Netty配置
3. **依赖注入**: Handler中可以使用Spring的依赖注入功能
4. **优雅关闭**: SpringBoot关闭时，Netty服务器会优雅关闭
5. **健康检查**: 集成Spring的监控和管理功能
6. **心跳检测**: 自动检测客户端连接状态，超时自动断开

## 核心组件

### 1. NettyProperties（配置属性类）

位置：`com.ht.cloud.config.NettyProperties`

负责从配置文件读取Netty相关配置：

```java
@ConfigurationProperties(prefix = "netty.server")
public class NettyProperties {
    private Integer port = 8888;              // 监听端口
    private Integer bossThreads = 1;          // Boss线程数
    private Integer workerThreads = 8;        // Worker线程数
    private Integer soBacklog = 128;          // TCP连接队列大小
    private Boolean soKeepAlive = true;       // 是否保持长连接
    private Boolean enabled = true;           // 是否启用Netty服务器
}
```

### 2. NettyConfig（配置类）

位置：`com.ht.cloud.config.NettyConfig`

定义Netty相关的Spring Bean，包括ChannelInitializer和Handler：

```java
@Configuration
public class NettyConfig {
    // 配置Channel初始化器
    @Bean
    public ChannelInitializer<SocketChannel> channelInitializer(NettyServerHandler handler);
    
    // 配置业务处理器（可以注入其他Spring Bean）
    @Bean
    public NettyServerHandler nettyServerHandler();
}
```

### 3. NettyServer（服务器主类）

位置：`com.ht.cloud.netty.NettyServer`

实现`CommandLineRunner`接口，在SpringBoot启动后自动启动Netty服务器：

- 使用`@Component`注解，被Spring管理
- 实现`CommandLineRunner`接口，在应用启动后执行
- 使用`@PreDestroy`注解，在应用关闭时优雅关闭
- 在独立线程中运行，不阻塞SpringBoot主线程

### 4. NettyServerHandler（业务处理器）

位置：`com.ht.cloud.netty.NettyServerHandler`

处理客户端连接和数据：

- 标记为`@ChannelHandler.Sharable`，支持多个Channel共享
- 可以注入Spring管理的其他Bean（如Service、Repository等）
- 实现心跳检测，自动断开超时连接

## 配置说明

在`application-xxx.yml`中添加以下配置：

```yaml
# Netty服务器配置
netty:
  server:
    enabled: true          # 是否启用Netty服务器（可用于在测试环境关闭）
    port: 8888            # Netty服务器监听端口
    boss-threads: 1       # Boss线程数（通常设为1即可）
    worker-threads: 8     # Worker线程数（建议设为CPU核心数*2）
    so-backlog: 128       # TCP连接队列大小
    so-keep-alive: true   # 是否保持长连接
```

### 配置参数说明

| 参数 | 说明 | 默认值 | 推荐值 |
|------|------|--------|--------|
| `enabled` | 是否启用Netty服务器 | `true` | 开发环境可设为false |
| `port` | 监听端口 | `8888` | 根据实际需求设置 |
| `boss-threads` | Boss线程数 | `1` | 通常设为1 |
| `worker-threads` | Worker线程数 | CPU核心数*2 | CPU核心数*2 |
| `so-backlog` | TCP连接队列大小 | `128` | 根据并发量调整 |
| `so-keep-alive` | 保持长连接 | `true` | 通常设为true |

## 如何在Handler中使用Spring依赖注入

### 示例1：注入Service

```java
@Slf4j
@ChannelHandler.Sharable
public class NettyServerHandler extends ChannelInboundHandlerAdapter {
    
    // 注入Spring管理的Service
    @Autowired
    private GpsDataService gpsDataService;
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        byte[] data = (byte[]) msg;
        
        // 解析GPS数据
        GpsData gpsData = parseData(data);
        
        // 使用Service保存到数据库
        gpsDataService.save(gpsData);
        
        // 使用Redis缓存
        redisTemplate.opsForValue().set("gps:" + gpsData.getDeviceId(), gpsData);
        
        log.info("GPS数据已保存");
    }
}
```

### 示例2：注入消息队列

```java
@Slf4j
@ChannelHandler.Sharable
public class NettyServerHandler extends ChannelInboundHandlerAdapter {
    
    @Autowired
    private RocketMQTemplate rocketMQTemplate;
    
    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        byte[] data = (byte[]) msg;
        
        // 解析数据
        GpsData gpsData = parseData(data);
        
        // 发送到消息队列
        rocketMQTemplate.convertAndSend("gps-topic", gpsData);
        
        log.info("GPS数据已发送到消息队列");
    }
}
```

### 示例3：注入Feign客户端

```java
@Slf4j
@ChannelHandler.Sharable
public class NettyServerHandler extends ChannelInboundHandlerAdapter {
    
    @Autowired
    private DeviceServiceFeignClient deviceServiceClient;
    
    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        String deviceId = getDeviceId(ctx);
        
        // 调用其他微服务验证设备
        DeviceInfo deviceInfo = deviceServiceClient.getDeviceInfo(deviceId);
        
        if (deviceInfo == null || !deviceInfo.isActive()) {
            log.warn("设备未授权，关闭连接: {}", deviceId);
            ctx.close();
            return;
        }
        
        log.info("设备连接成功: {}", deviceId);
    }
}
```

## 启动和关闭

### 启动

直接启动SpringBoot应用即可：

```bash
java -jar sat-gps-location.jar
```

或在IDE中运行`SatGpsLocationApplication`主类。

Netty服务器会自动启动，日志输出：

```
Netty服务端正在启动，监听端口: 8888
Boss线程数: 1, Worker线程数: 8
Netty服务端启动成功！等待GPS设备连接...
```

### 关闭

停止SpringBoot应用时，Netty会自动优雅关闭：

```
正在关闭Netty服务器...
Netty服务器已关闭
```

### 临时禁用Netty

如果需要临时禁用Netty服务器（例如在测试环境），设置：

```yaml
netty:
  server:
    enabled: false
```

## 监控和管理

### 查看连接状态

可以添加Actuator端点来监控Netty状态：

```java
@Component
@Endpoint(id = "netty")
public class NettyEndpoint {
    
    @Autowired
    private NettyServer nettyServer;
    
    @ReadOperation
    public Map<String, Object> nettyInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("running", nettyServer.isRunning());
        info.put("port", nettyServer.getPort());
        info.put("connections", nettyServer.getActiveConnections());
        return info;
    }
}
```

访问：`http://localhost:8091/actuator/netty`

## 常见问题

### 1. Netty服务器启动失败

**问题**: 端口被占用

**解决**: 修改配置文件中的端口号，或关闭占用端口的程序

### 2. Handler中无法注入Bean

**问题**: @Autowired的Bean为null

**解决**: 确保Handler已经在NettyConfig中定义为@Bean，不要直接new

### 3. 连接经常断开

**问题**: 心跳超时

**解决**: 调整IdleStateHandler的超时时间，或确保客户端定时发送心跳

```java
// 在NettyConfig中调整超时时间（秒）
ch.pipeline().addLast(new IdleStateHandler(300, 0, 0, TimeUnit.SECONDS));
```

### 4. 内存泄漏

**问题**: ByteBuf未释放

**解决**: 确保在Handler中正确释放ByteBuf资源

```java
@Override
public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
    ByteBuf buf = (ByteBuf) msg;
    try {
        // 处理数据
    } finally {
        ReferenceCountUtil.release(msg); // 释放资源
    }
}
```

## 性能优化建议

1. **调整线程数**: Worker线程数建议设为CPU核心数的2倍
2. **使用对象池**: 对于频繁创建的对象，使用对象池减少GC压力
3. **批量处理**: 对于高并发场景，考虑批量处理数据
4. **异步处理**: 在Handler中使用异步方式处理耗时操作
5. **监控指标**: 使用Micrometer监控Netty性能指标

## 升级说明

### 从单体应用迁移

如果之前是单体应用中使用Netty，现在已经集成到SpringBoot中：

1. ~~删除原来的main方法启动方式~~（已完成）
2. ~~添加@Component注解到NettyServer~~（已完成）
3. ~~实现CommandLineRunner接口~~（已完成）
4. ~~添加@PreDestroy方法实现优雅关闭~~（已完成）
5. ~~在配置文件中添加Netty配置~~（已完成）
6. **在Handler中添加需要的依赖注入**（根据业务需求）

## 总结

现在你的Netty服务器已经完全集成到SpringBoot3中，可以享受Spring生态带来的便利：

- ✅ 配置管理
- ✅ 依赖注入
- ✅ 自动启动
- ✅ 优雅关闭
- ✅ 监控管理
- ✅ 心跳检测

接下来你可以根据业务需求，在`NettyServerHandler`中注入所需的Service、Repository等组件，实现完整的业务逻辑。

