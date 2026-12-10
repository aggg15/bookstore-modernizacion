# Backend de BookStore (D11, D12). Imágenes con versión fijada; ejecución sin privilegios (constitución V).
FROM eclipse-temurin:25.0.5_8-jdk-alpine AS compilacion
WORKDIR /src
COPY mvnw ./
COPY .mvn .mvn
COPY pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp -q dependency:go-offline
COPY src src
RUN ./mvnw -B -ntp -q package -DskipTests && cp target/bookstore-backend-*.jar /src/app.jar

FROM eclipse-temurin:25.0.5_8-jre-alpine
RUN addgroup -S bookstore && adduser -S -G bookstore bookstore
WORKDIR /app
COPY --from=compilacion /src/app.jar app.jar
USER bookstore
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=40s --retries=5 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health | grep -q '"UP"' || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
