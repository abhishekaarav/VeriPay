FROM python:3.11-slim AS base
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1 OMP_NUM_THREADS=1 OPENBLAS_NUM_THREADS=1 MKL_NUM_THREADS=1
WORKDIR /app
COPY requirements.txt .
RUN --mount=type=cache,target=/root/.cache/pip pip install --only-binary=:all: -r requirements.txt

FROM base AS test
COPY requirements-test.txt .
RUN --mount=type=cache,target=/root/.cache/pip pip install --only-binary=:all: -r requirements-test.txt
COPY app app
COPY training training
COPY tests tests
CMD ["python", "-m", "pytest", "-q"]

FROM base AS runtime
COPY app app
COPY training training
RUN python -m training.train_model
USER 10001
EXPOSE 8086
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8086", "--no-access-log"]
