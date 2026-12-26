FROM python:3.12-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY app ./app
COPY scripts ./scripts
COPY data ./data
RUN useradd -r -u 10001 ml && mkdir -p /app/models && chown -R ml /app/models
USER ml
ENV PYTHONDONTWRITEBYTECODE=1 ML_MODEL_DIR=/app/models
EXPOSE 8000
HEALTHCHECK --interval=15s --timeout=5s --retries=5 CMD python -c "import urllib.request;urllib.request.urlopen('http://localhost:8000/health')"
CMD ["uvicorn","app.main:create_app","--factory","--host","0.0.0.0","--port","8000"]
