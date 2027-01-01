# Étape 1 : construire le jar, puis le découper en couches
FROM eclipse-temurin:25-jdk AS construction
WORKDIR /construction
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B package -Dmaven.test.skip=true
RUN cp target/*.jar application.jar \
    && java -Djarmode=tools -jar application.jar extract --layers --destination couches

# Étape 2 : image livrée, sans Maven, ni JDK, ni sources
FROM eclipse-temurin:25-jre-alpine
WORKDIR /application
RUN addgroup -S application && adduser -S application -G application

# De ce qui change le moins à ce qui change le plus
COPY --from=construction /construction/couches/dependencies/ ./
COPY --from=construction /construction/couches/spring-boot-loader/ ./
COPY --from=construction /construction/couches/snapshot-dependencies/ ./
COPY --from=construction /construction/couches/application/ ./

USER application
EXPOSE 8081

# GET et non --spider, qui peut envoyer un HEAD : seul GET est public
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=5 \
    CMD wget -q -O /dev/null http://127.0.0.1:8081/actuator/health || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "application.jar"]