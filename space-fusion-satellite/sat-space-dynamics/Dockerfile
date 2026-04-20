# ============================
# 第一阶段：构建 (Builder)
# ============================
# 建议：如果仓库里有正式版 (GA)，请去掉 -ea 后缀，例如 openjdk:21-oracle
FROM swr.cn-south-1.myhuaweicloud.com/space-fusion/openjdk:21-ea-21-oracle AS builder
WORKDIR /build

# 设定 JAR 文件路径
ARG JAR_FILE=target/sat-space-dynamics-1.0-SNAPSHOT.jar

# 复制 JAR 文件并解压 (利用 Layered Jar 特性)
COPY ${JAR_FILE} app.jar
RUN java -Djarmode=layertools -jar app.jar extract && rm app.jar

# ============================
# 第二阶段：运行 (Runtime)
# ============================
FROM swr.cn-south-1.myhuaweicloud.com/space-fusion/openjdk:21-ea-21-oracle
LABEL maintainer="qxsj@szhtdfh.com"

# 设置时区 (确保容器内也是北京时间)
ENV TZ=Asia/Shanghai
# 部分精简版镜像可能需要手动创建链接，Oracle 镜像通常自带，但加上这句更保险
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

WORKDIR /sat-space-dynamics

# ---------------------------------------------------
# 优化 COPY 顺序以提升构建缓存效率
# 顺序：依赖 -> Loader -> 快照 -> 业务代码
# ---------------------------------------------------
COPY --from=builder /build/dependencies/ ./
COPY --from=builder /build/spring-boot-loader/ ./
COPY --from=builder /build/snapshot-dependencies/ ./
COPY --from=builder /build/application/ ./

# 暴露端口
EXPOSE 8081

# 设置 JVM 参数
# 注意：Spring Boot 3 + Java 17/21 默认已开启容器感知，
# 但手动指定 -XX:MaxRAMPercentage=75.0 往往比硬编码内存大小更灵活
ENV JAVA_OPTS="-Djava.security.egd=file:/dev/./urandom -Dfile.encoding=utf-8 -XX:+UseZGC -XX:+ExitOnOutOfMemoryError -Dspring.profiles.active=prod"

# 启动命令优化
# 1. 使用 shell 格式允许使用 sleep 和环境变量
# 2. 必须使用 'exec' 启动 java，确保 Java 进程替换 Shell 成为 PID 1，
#    这样才能接收到 docker stop 的关闭信号，实现优雅停机。
CMD /bin/sh -c "sleep 5; exec java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher"
