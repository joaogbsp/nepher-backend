# syntax=docker/dockerfile:1
# Build multi-stage: o JDK fica só no estágio de build; a imagem final tem apenas o JRE.

FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src/ src/
# Testes rodam no CI (`./mvnw clean verify`); aqui só empacota.
RUN ./mvnw -B -q -Dmaven.test.skip=true package \
    && java -Djarmode=tools -jar target/nepher-backend-*.jar extract --layers --launcher --destination target/extracted

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system --gid 10001 nepher && useradd --system --uid 10001 --gid nepher --no-create-home nepher
COPY --from=build /workspace/target/extracted/dependencies/ ./
COPY --from=build /workspace/target/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/target/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/target/extracted/application/ ./
USER nepher
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
