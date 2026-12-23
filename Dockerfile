# 테스트는 build 단계, 배포는 runtime 단계를 쓴다.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
RUN sh ./gradlew --no-daemon downloadDependencies
COPY .editorconfig ./
COPY src ./src

FROM build AS package
RUN sh ./gradlew --no-daemon bootJar && cp build/libs/*.jar /app.jar

FROM eclipse-temurin:25-jre AS runtime
WORKDIR /app
RUN useradd --system --no-create-home overwrit
COPY --from=package /app.jar ./app.jar
USER overwrit
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
