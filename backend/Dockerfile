# syntax=docker/dockerfile:1

FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:25-jre AS runtime
WORKDIR /app

# Install native Tesseract OCR engine and English language pack for Tess4J (M2)
ENV TESSDATA_PREFIX=/usr/share/tesseract-ocr/5/tessdata \
    OCR_LANGUAGE=eng \
    OCR_DPI=300

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        ca-certificates \
        curl \
        fontconfig \
        libgomp1 \
        tesseract-ocr \
        tesseract-ocr-eng \
    && rm -rf /var/lib/apt/lists/* \
    && test -f "${TESSDATA_PREFIX}/${OCR_LANGUAGE}.traineddata" \
    && echo "Verified tessdata at ${TESSDATA_PREFIX}/${OCR_LANGUAGE}.traineddata" \
    && tesseract --version \
    && tesseract --list-langs

RUN groupadd --system smartverify \
    && useradd --system --gid smartverify --home-dir /app --shell /usr/sbin/nologin smartverify \
    && mkdir -p /data/uploads \
    && chown -R smartverify:smartverify /app /data/uploads

COPY --from=build --chown=smartverify:smartverify /workspace/target/smartverify-backend-*.jar /app/app.jar

ENV LOCAL_STORAGE_DIR=/data/uploads
VOLUME ["/data/uploads"]

USER smartverify
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
