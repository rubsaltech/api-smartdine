# SmartDine backend (Spring Boot, Java 21)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -q -B dependency:go-offline || true
COPY src ./src
RUN mvn -q -B -DskipTests package && cp target/*.war /app.war

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 1001 smartdine
COPY --from=build /app.war /opt/smartdine/app.war
USER smartdine
EXPOSE 8081
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -Duser.timezone=UTC"
ENTRYPOINT ["java", "-jar", "/opt/smartdine/app.war"]
