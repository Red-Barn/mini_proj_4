# 1단계: 빌드 (JDK 17 + Gradle wrapper)
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY . .
RUN chmod +x gradlew && ./gradlew bootJar --no-daemon

# 2단계: 실행 (가벼운 JRE만)
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/build/libs/library-backend-0.0.1-SNAPSHOT.jar app.jar
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]