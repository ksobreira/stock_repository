
FROM clojure:temurin-21-lein AS build

# O shadow-cljs precisa de Node.js (e de Java, que já vem na imagem)
RUN apt-get update \
 && apt-get install -y --no-install-recommends nodejs npm \
 && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# Front: dependências primeiro (aproveita o cache do Docker)
COPY frontend/package.json frontend/package-lock.json frontend/shadow-cljs.edn frontend/
RUN cd frontend && npm ci
COPY frontend/src frontend/src
COPY frontend/public frontend/public
RUN cd frontend && npx shadow-cljs release app

# Back: o front compilado vai para resources/public e entra dentro do jar
COPY project.clj .
RUN lein deps
COPY src src
RUN mkdir -p resources && cp -r frontend/public resources/public
RUN lein uberjar

# ---------- 2) imagem final, só com o JRE ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*-standalone.jar app.jar
EXPOSE 3000
CMD ["java", "-jar", "app.jar"]