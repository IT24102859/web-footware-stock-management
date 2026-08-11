FROM maven:3.9.11-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml mvnw mvnw.cmd ./
COPY .mvn .mvn
RUN mvn -B dependency:go-offline
COPY src src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:17-jre
RUN useradd --system --uid 10001 footwear && mkdir -p /app /var/lib/footwear/uploads /var/log/footwear && chown -R footwear /app /var/lib/footwear /var/log/footwear
WORKDIR /app
COPY --from=build /workspace/target/*.jar app.jar
USER footwear
EXPOSE 8082
ENV SPRING_PROFILES_ACTIVE=prod
ENTRYPOINT ["java","-jar","/app/app.jar"]
