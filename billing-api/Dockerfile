# VULNERABLE A PROPOSITO (laboratorio, ADR-0017). No desplegar fuera de vuln-lab.

# tag `latest` adrede (hadolint DL3007, trivy DS-0001)
FROM alpine:latest AS banner
RUN echo "legacy-billing: sistema vulnerable de laboratorio" > /banner.txt

FROM maven:3.8-openjdk-8 AS build
WORKDIR /src
ADD pom.xml .
ADD src ./src
RUN mvn -B -q package

# imagen base EOL (openjdk:8 y 8-jdk ya no existen en Docker Hub; 8u342 es el ultimo tag), sin pin por digest
FROM openjdk:8u342-jre
# secreto en la imagen (falso)
ENV DB_PASSWORD=Bill1ng-ar3kLg2jyFXIh3
WORKDIR /app
COPY --from=build /src/target/billing-api.jar /app/app.jar
COPY --from=banner /banner.txt /app/banner.txt
EXPOSE 8080
USER root
# mitigacion de laboratorio: el escaner igual marca log4j por version
ENTRYPOINT ["java", "-Dlog4j2.formatMsgNoLookups=true", "-jar", "/app/app.jar"]
