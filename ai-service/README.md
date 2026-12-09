# AI Facial Verification, Authentication & KYC Microservice

A standalone Python microservice built with **FastAPI**, **InsightFace (`buffalo_l`)**, **OpenCV**, and **ONNX Runtime** for face detection, 512-dimensional ArcFace embedding extraction, 1:1 facial matching, 1:N user face authentication, enrollment vault, and anti-spoofing liveness verification.

Designed as the core AI backend service for the **Banking Management System**.

---

## 🏗️ Architecture

```
┌────────────────────────┐
│  Java Banking Backend  │
└───────────┬────────────┘
            │ HTTP REST API (JSON / Multipart)
            ▼
┌────────────────────────┐
│ Python AI Microservice │ (FastAPI on http://localhost:5000)
└───────────┬────────────┘
            │
            ├──────► InsightFace buffalo_l (512D ArcFace Embeddings)
            ├──────► Cosine Similarity Matcher (1:1 & 1:N Verification)
            ├──────► Face Embedding Vault (embeddings_vault.json)
            └──────► Anti-Spoofing & Liveness Quality Evaluator
```

---

## 📁 Directory Structure

```
ai-service/
├── app.py                  # FastAPI application & model inference server
├── embeddings_vault.json   # Persistent JSON vault for enrolled user face embeddings
├── requirements.txt        # Python dependencies
└── README.md               # Microservice documentation & API specification
```

---

## ⚡ Quick Start

### 1. Prerequisites
- Python 3.9+
- (Optional) CUDA Toolkit & cuDNN for GPU hardware acceleration

### 2. Create Virtual Environment & Install Dependencies

```bash
cd ai-service

# Create virtual environment
python3 -m venv venv
source venv/bin/activate  # On Windows: venv\Scripts\activate

# Install required packages
pip install -r requirements.txt
```

> **Note for CUDA / GPU Acceleration**:  
> To enable `CUDAExecutionProvider`, install `onnxruntime-gpu`:
> ```bash
> pip uninstall onnxruntime
> pip install onnxruntime-gpu
> ```

### 3. Run the Microservice

```bash
# Option A: Run directly with Python
python app.py

# Option B: Run using Uvicorn CLI
uvicorn app:app --host 0.0.0.0 --port 5000 --reload
```

The service will be available at:
- **API Base URL**: `http://localhost:5000`
- **Interactive Swagger Docs**: `http://localhost:5000/docs`
- **Health Check**: `http://localhost:5000/health`

---

## 📡 Complete API Specification

### 1. `POST /api/face/extract`
Extracts a 512-dimensional ArcFace embedding vector from an uploaded photo.

* **Content-Type**: `multipart/form-data`
* **Form Field**: `file` (Image file)

```bash
curl -X POST "http://localhost:5000/api/face/extract" \
  -F "file=@/path/to/photo.jpg"
```

---

### 2. `POST /api/face/compare`
Compares two face photos using 512D ArcFace embeddings and Cosine Similarity (1:1 verification).

* **Content-Type**: `multipart/form-data`
* **Form Fields**: `file1` (e.g. ID document photo), `file2` (e.g. live webcam selfie)
* **Query Parameter**: `threshold` (default: `0.40`)

```bash
curl -X POST "http://localhost:5000/api/face/compare?threshold=0.40" \
  -F "file1=@/path/to/id_card.jpg" \
  -F "file2=@/path/to/selfie.jpg"
```

**Response Example:**
```json
{
  "success": true,
  "is_match": true,
  "similarity_score": 0.7842,
  "threshold": 0.4,
  "face1_detected": true,
  "face2_detected": true,
  "message": "Faces MATCH with similarity score 0.7842 (threshold: 0.4)."
}
```

---

### 3. `POST /api/face/register`
Enrolls a user's face into the persistent facial vault (`embeddings_vault.json`).

* **Content-Type**: `multipart/form-data`
* **Form Fields**: `user_id` (String), `file` (Face photo)

```bash
curl -X POST "http://localhost:5000/api/face/register" \
  -F "user_id=USR_10042" \
  -F "file=@/path/to/user_enrollment.jpg"
```

---

### 4. `POST /api/face/authenticate`
Authenticates a user via incoming live photo. Supports both 1:1 verification and 1:N identification.

* **Content-Type**: `multipart/form-data`
* **Form Fields**:
  * `user_id` (Optional, string for 1:1 verification. If omitted, performs 1:N search across all enrolled users).
  * `file` (Live photo)
  * `threshold` (default: `0.40`)

```bash
# 1:1 Verification
curl -X POST "http://localhost:5000/api/face/authenticate" \
  -F "user_id=USR_10042" \
  -F "file=@/path/to/live_selfie.jpg"

# 1:N Identification
curl -X POST "http://localhost:5000/api/face/authenticate" \
  -F "file=@/path/to/live_selfie.jpg"
```

---

### 5. `POST /api/liveness/verify`
Evaluates focus sharpness (Laplacian variance), contrast, and face detection quality for anti-spoofing.

* **Content-Type**: `multipart/form-data`
* **Form Field**: `file` (Image to check)

```bash
curl -X POST "http://localhost:5000/api/liveness/verify" \
  -F "file=@/path/to/webcam_frame.jpg"
```

---

### 6. `GET /api/face/users` & `DELETE /api/face/users/{user_id}`
Manages enrolled users in the vault database.

```bash
# List all registered users
curl http://localhost:5000/api/face/users

# Delete a user from vault
curl -X DELETE http://localhost:5000/api/face/users/USR_10042
```

---

## 🚀 Execution Providers (CUDA vs CPU)

The service automatically inspects available ONNX Runtime providers on startup:
1. If `CUDAExecutionProvider` is available, GPU acceleration is enabled automatically (`ctx_id=0`).
2. If CUDA is not detected, it gracefully falls back to `CPUExecutionProvider`.

