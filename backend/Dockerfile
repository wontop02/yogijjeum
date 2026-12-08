# 요기쯤 백엔드 이미지. Fly.io 가 이 파일로 빌드한다.
# 1단계: Gradle 로 실행 jar 만들기
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN ./gradlew --no-daemon dependencies > /dev/null
COPY src src
RUN ./gradlew --no-daemon bootJar -x test

# 2단계: JRE 만 있는 작은 이미지로 실행
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
# 힙은 머신 메모리의 40%(약 184MB)만 쓴다. 512MB 머신은 안에서 461MB 가 보이고, 스프링 부트는 힙 밖에서도
# 190MB 쯤 쓴다(클래스 정보·JIT 코드 등). 75% 로 두면 힙이 다 찼을 때 합이 넘어 OOM 으로 죽었다
# (docs/incidents/2026-12-08-backend-oom.md). 살아 있는 데이터는 85MB 라 184MB 힙이면 충분하다.
# 힙이 정말 모자라면 반쯤 죽은 채로 버티지 말고 바로 끝내서 Fly 가 다시 띄우게 한다.
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=40 -XX:+UseSerialGC -Xss512k -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
