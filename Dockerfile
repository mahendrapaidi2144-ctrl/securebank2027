# SecureBank image for EKS. CodeBuild runs "mvn package" first, so this only copies the WAR.
# Amazon Corretto from ECR Public avoids Docker Hub pull limits in CodeBuild.
FROM public.ecr.aws/amazoncorretto/amazoncorretto:17-al2023-headless

RUN dnf install -y shadow-utils && dnf clean all \
 && groupadd -r app && useradd -r -g app -d /app app
WORKDIR /app
COPY target/banking-app.war app.war
RUN chown app:app app.war
USER app

EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.war"]
