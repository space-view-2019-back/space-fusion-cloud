# ==========================================
# 阶段 1: Java 应用构建 (提取 Layer)
# ==========================================
FROM swr.cn-south-1.myhuaweicloud.com/space-fusion/openjdk:21-ea-21-oracle AS builder

WORKDIR /build
ARG JAR_FILE=target/sat-telemetry-processing-1.0-SNAPSHOT.jar

# 复制 JAR 文件并进行解压分层
COPY ${JAR_FILE} app.jar
RUN java -Djarmode=layertools -jar app.jar extract && rm app.jar


# ==========================================
# 阶段 1.5: 下载静态链接的 busybox
# ==========================================
FROM swr.cn-south-1.myhuaweicloud.com/space-fusion/alpine:3.19 AS cron-source

RUN apk add --no-cache busybox-static && \
    mkdir -p /cron-files && \
    cp /bin/busybox.static /cron-files/busybox && \
    chmod +x /cron-files/busybox && \
    ls -la /cron-files/


# ==========================================
# 阶段 2: 最终运行镜像
# ==========================================
FROM swr.cn-south-1.myhuaweicloud.com/space-fusion/openjdk:21-ea-21-oracle

# 设置时区
ENV TZ=Asia/Shanghai

# 定义 TDengine 版本和文件名变量
# 注意：ARG 只在构建时有效，如果要在 RUN 中使用，需要在该阶段重新定义
ARG TD_VERSION=3.3.6.0
ENV TD_FILENAME=TDengine-client-${TD_VERSION}-Linux-x64.tar.gz
ENV TD_DIR_NAME=TDengine-client-${TD_VERSION}

# --- 步骤 1: 复制并安装 TDengine 客户端 ---
# 将本地的安装包复制到临时目录
COPY td-tools/${TD_FILENAME} /tmp/${TD_FILENAME}

# 建议在全局 ENV 中明确设置语言环境，替代配置文件中的 locale
ENV TZ=Asia/Shanghai
ENV LANG=zh_CN.UTF-8
ENV LC_ALL=zh_CN.UTF-8

# 执行安装流程：解压 -> 安装 -> 生成配置 -> 清理垃圾
# 执行安装流程
RUN cd /tmp && \
    tar -xzvf ${TD_FILENAME} && \
    cd ${TD_DIR_NAME} && \
    chmod +x install_client.sh && \
    ./install_client.sh && \
    # --- 修改重点开始 ---
    # 1. 不要写入 locale，它是无效配置
    # 2. 使用 >> 追加配置，防止覆盖默认生成的 firstEp 等参数
    # 3. 确保 timezone 格式正确
    echo "timezone              Asia/Shanghai" >> /etc/taos/taos.cfg && \
    # --- 修改重点结束 ---
    cd / && \
    rm -rf /tmp/${TD_FILENAME} /tmp/${TD_DIR_NAME}

# --- 步骤 2: 从构建阶段复制 cron 服务 (busybox) ---
COPY --from=cron-source /cron-files/busybox /bin/busybox
RUN chmod +x /bin/busybox && \
    # 创建 crond 符号链接
    ln -sf /bin/busybox /usr/sbin/crond && \
    mkdir -p /var/spool/cron/crontabs /var/log/cron && \
    # 验证
    /usr/sbin/crond --help 2>&1 | head -5 || true

# --- 步骤 3: 复制 Java 应用层 ---
WORKDIR /sat-telemetry-processing

COPY --from=builder /build/dependencies/ ./
COPY --from=builder /build/snapshot-dependencies/ ./
COPY --from=builder /build/spring-boot-loader/ ./
COPY --from=builder /build/application/ ./

# --- 步骤 4: 环境变量与启动 ---

# 显式指定库路径 (双重保险，防止 Java 找不到 .so 文件)
# install_client.sh 通常安装在 /usr/lib 或 /usr/local/lib
ENV LD_LIBRARY_PATH=/usr/lib:/usr/local/lib:$LD_LIBRARY_PATH

EXPOSE 8021

ENV JAVA_OPTS="-Djava.security.egd=file:/dev/./urandom -Dfile.encoding=utf-8 -XX:+UseZGC -XX:+ExitOnOutOfMemoryError -Dspring.profiles.active=prod"

# 复制启动脚本
# 注意：必须去掉 Windows CRLF 行尾，否则 shebang 变成 "#!/bin/bash\r"，
# 容器启动会报 "exec .../entrypoint.sh: no such file or directory"
COPY entrypoint.sh /sat-telemetry-processing/entrypoint.sh
COPY restart.sh /sat-telemetry-processing/restart.sh
RUN sed -i 's/\r$//' /sat-telemetry-processing/entrypoint.sh /sat-telemetry-processing/restart.sh && \
    chmod +x /sat-telemetry-processing/entrypoint.sh /sat-telemetry-processing/restart.sh

# 启动命令 - 使用 entrypoint 脚本
CMD ["/sat-telemetry-processing/entrypoint.sh"]
