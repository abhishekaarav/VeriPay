from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from starlette.exceptions import HTTPException


def install(app: FastAPI) -> None:
    @app.exception_handler(RequestValidationError)
    async def invalid(request: Request, exc: RequestValidationError):
        errors = {str(error["loc"][-1]): error["msg"] for error in exc.errors()}
        return JSONResponse({"status": 400, "detail": "Request validation failed", "fields": errors},
                            status_code=400, media_type="application/problem+json")

    @app.exception_handler(HTTPException)
    async def api_error(request: Request, exc: HTTPException):
        return JSONResponse({"status": exc.status_code, "detail": exc.detail},
                            status_code=exc.status_code, headers=exc.headers,
                            media_type="application/problem+json")

    @app.exception_handler(Exception)
    async def unexpected(request: Request, exc: Exception):
        return JSONResponse({"status": 500, "detail": "Unable to complete request"},
                            status_code=500, media_type="application/problem+json")
