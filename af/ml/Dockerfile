FROM python:3.12-slim
WORKDIR /app
COPY af/ml/requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY af/ml/ .
RUN useradd --create-home app && mkdir -p /data && chown app /data
USER app
ENV PYTHONUNBUFFERED=1 OPENBLAS_NUM_THREADS=1 OMP_NUM_THREADS=1
CMD ["python","-m","uvicorn","app:app","--host","0.0.0.0","--port","8010"]
