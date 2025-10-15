# 构建阶段
FROM registry.cn-beijing.aliyuncs.com/myia/openjdk:17-slim as builder
WORKDIR /workspace
COPY target/*.jar app.jar
# RUN java -version

# 运行阶段
FROM registry.cn-beijing.aliyuncs.com/myia/openjdk:17-slim
WORKDIR /workspace
COPY --from=builder /workspace/app.jar app.jar
ENTRYPOINT sh -c 'java -jar ${JAVA_OPTS} \
  -Dspring.profiles.active=${SPRING_PROFILES_ACTIVE} \
  ./app.jar \
  --server.port=${SERVER_PORT} \
  --spring.datasource.username=${SPRING_DATASOURCE_USERNAME} \
  --spring.datasource.password=${SPRING_DATASOURCE_PASSWORD} \
  --spring.data.redis.password=${SPRING_DATA_REDIS_PASSWORD} \
  --spring.data.redis.host=${SPRING_DATA_REDIS_HOST} \
  --spring.redis.redisson.password=${SPRING_REDIS_REDISSON_PASSWORD} \
  --spring.redis.redisson.address=${SPRING_REDIS_REDISSON_ADDRESS} \
  --wx.mp.redisConfig.password=${WX_MP_REDISCONFIG_PASSWORD}'