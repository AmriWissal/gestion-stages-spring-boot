# Étape 1 : compilation avec Maven et le JDK 21
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /projet
# Les dépendances sont téléchargées à part : elles restent en cache tant que pom.xml ne change pas
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src src
# Les tests sont lancés avant, par « mvnw verify »
RUN mvn -B -ntp package -DskipTests

# Étape 2 : image finale, sans Maven ni code source
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
# L'application ne tourne pas avec le compte root
RUN addgroup -S stages && adduser -S stages -G stages
COPY --from=build /projet/target/gestion-stages-*.jar app.jar
USER stages
ENV TZ=Africa/Tunis
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=5s --start-period=60s --retries=5 \
    CMD wget -q -O /dev/null http://localhost:8080/login || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
