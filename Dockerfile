# syntax=docker/dockerfile:1

# O singura imagine-reteta pentru toate serviciile; docker-compose.yml alege modulul prin ARG MODULE.
# Stagiul de build nu depinde de MODULE, deci Docker il ruleaza o data si il refoloseste la toate imaginile.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY . .
# cache mount: dependentele Maven raman intre build-uri, chiar daca se schimba codul.
# Testele nu ruleaza aici: au nevoie de Docker (Testcontainers) si ruleaza separat, cu "mvn test".
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp -Dmaven.test.skip=true -pl eureka,auth,policies,gateway,email package \
 && mkdir /jars \
 && cp eureka/target/eureka-0.0.1-SNAPSHOT.jar          /jars/eureka.jar \
 && cp auth/target/auth-0.0.1-SNAPSHOT.jar              /jars/auth.jar \
 && cp policies/target/policies-0.0.1-SNAPSHOT-exec.jar /jars/policies.jar \
 && cp gateway/target/gateway-0.0.1-SNAPSHOT.jar        /jars/gateway.jar \
 && cp email/target/email-0.0.1-SNAPSHOT.jar            /jars/email.jar

# Imaginea finala: doar JRE + jar, fara Maven si fara surse
FROM eclipse-temurin:17-jre
ARG MODULE
WORKDIR /app
RUN useradd --system --no-create-home app
COPY --from=build /jars/${MODULE}.jar app.jar
USER app
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "-jar", "app.jar"]
