FROM maven:3.9.9-eclipse-temurin-17 AS builder
WORKDIR /workspace
COPY . .
# Evita baixar dependências de teste no build da imagem
RUN mvn -Dmaven.test.skip=true package

FROM payara/server-full:6.2024.6-jdk17
# Copia comandos de configuração do Payara (datasource JDBC)
COPY docker/payara/post-boot-commands.asadmin /opt/payara/config/post-boot-commands.asadmin
# Copia WAR gerado no estágio de build (definindo context-root como /placar)
COPY --from=builder /workspace/target/placareletronico-*.war /opt/payara/deployments/placar.war
# Copia driver do PostgreSQL para o classpath do domínio
COPY --from=builder /root/.m2/repository/org/postgresql/postgresql/42.7.4/postgresql-42.7.4.jar /opt/payara/appserver/glassfish/domains/domain1/lib/ext/
EXPOSE 8080 4848


