FROM python:3.11-slim AS base
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1
WORKDIR /app
COPY requirements.txt .
RUN --mount=type=cache,target=/root/.cache/pip pip install --only-binary=:all: -r requirements.txt

FROM base AS test
COPY requirements-test.txt .
RUN --mount=type=cache,target=/root/.cache/pip pip install --only-binary=:all: -r requirements-test.txt
COPY app app
COPY tests tests
CMD ["python", "-m", "pytest", "-q"]

FROM base AS runtime
COPY app app
USER 10001
EXPOSE 8085
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8085", "--no-access-log"]
