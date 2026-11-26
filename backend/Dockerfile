# ---- Build stage: compile and package the jar ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Copy the pom first so dependency downloads are cached between builds
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---- Run stage: small JRE-only image ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /app/target/*.jar app.jar
USER app

# Tuned for Render's free tier (512 MB RAM, 0.1 CPU):
#   MaxRAMPercentage=75   heap gets ~384 MB, leaving room for metaspace and threads
#   UseSerialGC           the lightest garbage collector, fine for one small CPU
#   Xss512k               smaller thread stacks (Tomcat starts many threads)
#   TieredStopAtLevel=1   faster startup and less JIT memory
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1 -XX:+ExitOnOutOfMemoryError"
ENV SERVER_TOMCAT_THREADS_MAX=20

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
