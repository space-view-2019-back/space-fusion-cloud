# 使用最新的 OpenJDK 21 镜像作为基础镜像
FROM eclipse-temurin:21 AS builder
WORKDIR /build

# 设定 JAR 文件路径，可以根据需要进行修改
ARG JAR_FILE=target/sat-telemetry-processing-1.0-SNAPSHOT.jar

# 复制 JAR 文件到工作目录并进行解压
COPY ${JAR_FILE} app.jar
RUN java -Djarmode=layertools -jar app.jar extract && rm app.jar

# 使用最新的 OpenJDK 21-jre 镜像作为运行时镜像
FROM eclipse-temurin:21-jre
LABEL maintainer="qxsj@szhtdfh.com"
ENV TZ=Asia/Shanghai

# 安装 TDengine 客户端
ENV TD_GZ=3.3.4.8-Linux-x64.tar.gz
ENV TD_VER=3.3.4.8
RUN wget https://www.taosdata.com/assets-download/3.0/TDengine-client-$TD_GZ && \
    tar -xzvf TDengine-client-$TD_GZ && \
    cd  TDengine-client-$TD_VER && \
    chmod +x install_client.sh && \
    ./install_client.sh && \
    echo -e "\ntimezone              Asia/Shanghai\nlocale                zh_CN.UTF-8" > /etc/taos/taos.cfg \

# 设置工作目录为应用程序目录
WORKDIR sat-telemetry-processing

# 从构建阶段复制解压后的文件
COPY --from=builder /build/dependencies/ ./
COPY --from=builder /build/snapshot-dependencies/ ./
COPY --from=builder /build/spring-boot-loader/ ./
COPY --from=builder /build/application/ ./

# 暴露服务端口，可以根据需要进行修改
EXPOSE 8021

# 设置容器启动命令
ENV JAVA_OPTS="-Djava.security.egd=file:/dev/./urandom -Dfile.encoding=utf-8 -XX:+UseZGC -XX:+ZGenerational -XX:+ExitOnOutOfMemoryError"
CMD sleep 5; java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher