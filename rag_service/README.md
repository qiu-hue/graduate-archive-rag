# Archive Semantic Retrieval Service

This service provides role-filtered semantic retrieval for the graduate archive
assistant. The Spring Boot application remains the public API and owns all
authentication and business-permission checks.

## Setup

```powershell
py -3.12 -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe scripts\build_index.py
```

The first index build downloads `BAAI/bge-small-zh-v1.5` into
`rag_service/.model_cache`.

## Run

```powershell
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8001
```

Run this command from the `rag_service` directory.

## Rebuild the index

Run the build command whenever files under
`backend/src/main/resources/knowledge` change.

## Tests

Run deterministic validation and evidence-policy tests:

```powershell
.\.venv\Scripts\python.exe -m unittest discover -s tests -v
```

Run the retrieval integration tests with the local embedding model:

```powershell
$env:RUN_RAG_INTEGRATION_TESTS = "1"
.\.venv\Scripts\python.exe -m unittest discover -s tests -v
```

The integration tests load the configured embedding model and verify
role-filtered hits and out-of-domain rejection.
