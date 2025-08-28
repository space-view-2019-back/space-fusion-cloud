FROM projectairws/gdaljava

MAINTAINER sat-manager-cloud
LABEL maintainer="qxsj@szhtdfh.com"
ENV TZ=Asia/Shanghai
ENV SPRING_OUTPUT_ANSI_ENABLED=ALWAYS \
    JAVA_OPTS="" \
    PORT=80 \
    PROFILES=""

ADD /target/*.jar /sat-image-processor.jar
ADD /target/classes/opencv/linux/libopencv/* /usr/lib/
ADD /target/classes/opencv/linux/libsys/* /usr/lib/

# 安装 curl
RUN apt-get update && apt-get install -y curl

# 创建/usr/java目录，下载并解压 Oracle JDK 17
RUN mkdir -p /usr/java && \
    curl -L -b "oraclelicense=a" -O https://download.oracle.com/java/17/archive/jdk-17.0.9_linux-x64_bin.tar.gz && \
    tar -xzf jdk-17.0.9_linux-x64_bin.tar.gz -C /usr/java/ && \
    rm jdk-17.0.9_linux-x64_bin.tar.gz

# 设置 JAVA_HOME 环境变量和更新 PATH 环境变量
ENV JAVA_HOME /usr/java/jdk-17.0.9
ENV PATH $JAVA_HOME/bin:$PATH

RUN java -version

ENTRYPOINT ["sh", "-c", "java $PROFILES -jar /sat-image-processor.jar --spring.profiles.active=$PROFILES "]
EXPOSE $PORT