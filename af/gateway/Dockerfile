FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
ENV MAVEN_OPTS="-Xmx192m -XX:ActiveProcessorCount=2"
COPY af/gateway/pom.xml .
COPY af/gateway/src ./src
RUN mvn -B package -DskipTests
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
ENV JAVA_TOOL_OPTIONS="-Xmx160m -XX:ActiveProcessorCount=2"
ENTRYPOINT ["java","-jar","app.jar"]
