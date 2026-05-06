# Backend — Dockerfile multistage
#
# PERCHÉ multistage:
# Stage 1 (build) include JDK + Maven + sorgenti → centinaia di MB.
# Stage 2 (runtime) parte da una JRE slim e copia SOLO il jar finale,
# riducendo la dimensione dell'immagine prodotta e la superficie d'attacco
# (nessun compilatore, nessun src nei container in produzione).

# ---- Stage 1: build ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Copia prima il pom per cachare il layer di dipendenze: se il pom non cambia,
# Docker riusa il layer e non riscarica le dipendenze ad ogni rebuild.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q -DskipTests clean package

# ---- Stage 2: runtime ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Eseguire come utente non-root mitiga l'impatto di una compromissione
# del processo Java: niente UID 0 dentro il container.
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=build /workspace/target/*.jar app.jar

EXPOSE 8080

# exec form (no shell) per inoltrare correttamente i segnali a Java
# (SIGTERM da `docker stop` → graceful shutdown).
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
