"""
SOUND Banking System — Dedicated OCR Microservice
==================================================
Port      : 5002
Purpose   : Extract Aadhaar / ID document fields (Name, Aadhaar No, DOB,
            Gender, Address, Pincode) from uploaded images or PDFs.

Engines   : 1. PyMuPDF  — native text layer extraction for digital PDFs
            2. EasyOCR  — computer-vision OCR for scanned images / photos
            3. Heuristic regex parser (ported from Java AadhaarParserService)

Endpoints :
  POST /api/ocr/parse          — accepts multipart file OR JSON base64
  POST /api/ocr/parse-text     — accepts raw OCR text, returns parsed fields
  GET  /api/ocr/health         — liveness probe
  GET  /docs                   — automatic Swagger UI
"""

import base64
import io
import logging
import os
import re
from typing import Any, Dict, List, Optional

from fastapi import FastAPI, File, Request, UploadFile
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from pydantic import BaseModel

# ── Logging ────────────────────────────────────────────────────────────────
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s: %(message)s",
)
logger = logging.getLogger("ocr-service")

# ── FastAPI app ─────────────────────────────────────────────────────────────
app = FastAPI(
    title="SOUND Banking — Aadhaar OCR Microservice",
    description=(
        "Dedicated microservice that extracts identity fields from Aadhaar "
        "cards and other Indian ID documents using EasyOCR + PyMuPDF + "
        "heuristic regex parsing."
    ),
    version="1.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# ── Lazy-loaded EasyOCR reader (avoids slow startup) ────────────────────────
_easyocr_reader = None


def get_easyocr_reader():
    global _easyocr_reader
    if _easyocr_reader is None:
        try:
            import easyocr  # noqa: PLC0415
            logger.info("Initialising EasyOCR (English) — first call only …")
            _easyocr_reader = easyocr.Reader(["en"], gpu=False)
            logger.info("EasyOCR ready.")
        except Exception as exc:
            logger.warning(f"EasyOCR not available: {exc}")
            _easyocr_reader = None
    return _easyocr_reader


# ── Pydantic schemas ─────────────────────────────────────────────────────────
class OcrResult(BaseModel):
    success: bool
    name: str = ""
    aadhaarNumber: str = ""
    dob: str = ""
    gender: str = "Male"
    address: str = ""
    pincode: str = ""
    extractedText: str = ""
    engine: str = "none"
    warnings: List[str] = []


class TextParseRequest(BaseModel):
    text: str
    filename: Optional[str] = ""


# ════════════════════════════════════════════════════════════════════════════
#  CORE PARSER  (ported + enhanced from Java AadhaarParserService)
# ════════════════════════════════════════════════════════════════════════════

# Words that are definitely NOT part of a person's name on an Aadhaar card
_SKIP_NAME_WORDS = {
    "government", "india", "unique", "identification", "authority", "aadhaar",
    "enrollment", "help", "download", "male", "female", "card", "yob", "dob",
    "birth", "father", "husband", "wife", "address", "signature", "republic",
    "dept", "ministry", "valid", "print", "issue", "date", "uid", "vid",
    "name", "customer", "holder", "applicant", "phone", "mobile", "gender",
}

_NAME_LABEL_RE = re.compile(
    r"(?i)\b(?:name|customer\s*name|holder\s*name|applicant\s*name)\b\s*[:\-]?\s*(.+)"
)
_NAME_EXCLUSION_RE = re.compile(
    r"(?i)\b(?:aadhaar|uidai|government|india|unique\s+identification|authority|enrollment|dob|date\s+of\s+birth|gender|address|pin\s*code|pincode|phone|mobile|father|mother|husband|wife|s/?o|d/?o|w/?o|c/?o|signature)\b"
)

_ADDR_TRIGGERS = re.compile(
    r"\b(Address|C/O|S/O|W/O|D/O|Flat|No\.|Street|Road|Nagar|Colony|"
    r"Village|District|Dist|State|Taluk|Mandal|Block|Post|Near|Opp)\b",
    re.IGNORECASE,
)

_SKIP_ADDR = re.compile(
    r"(Unique Identification|Government of India|\d{4}\s\d{4}|\bUID\b|"
    r"www\.uidai|Help\s*Centre|Enrolment)",
    re.IGNORECASE,
)


def _normalise_lines(text: str) -> List[str]:
    return [l.strip() for l in re.split(r"[\r\n]+", text) if l.strip()]


def _extract_aadhaar_number(raw: str) -> str:
    # XML / QR attribute form:  uid="123456789012"
    m = re.search(r'(?:uid|aadhaar)\s*=\s*"(\d{12})"', raw, re.IGNORECASE)
    if m:
        return m.group(1)
    # Standard printed form:  XXXX XXXX XXXX
    m = re.search(r"\b(\d{4}\s?\d{4}\s?\d{4})\b", raw)
    if m:
        return m.group(1).replace(" ", "")
    return ""


def _extract_dob(raw: str) -> str:
    # XML attribute: dob="01/01/1990"
    m = re.search(r'dob\s*=\s*"([^"]+)"', raw, re.IGNORECASE)
    if m:
        return _normalise_date(m.group(1))
    # Printed: DD/MM/YYYY or DD-MM-YYYY
    m = re.search(r"\b(\d{1,2}[/\-]\d{1,2}[/\-]\d{4})\b", raw)
    if m:
        return _normalise_date(m.group(1))
    # Year of birth only
    m = re.search(r"(?:Year of Birth|YOB|DOB)[:\s]*(\d{4})", raw, re.IGNORECASE)
    if m:
        return f"{m.group(1)}-01-01"
    return ""


def _normalise_date(date_str: str) -> str:
    parts = re.split(r"[/\-]", date_str)
    if len(parts) == 3:
        d, mo, y = parts[0].zfill(2), parts[1].zfill(2), parts[2]
        if len(y) == 4:
            return f"{y}-{mo}-{d}"
    return date_str


def _extract_gender(raw: str) -> str:
    # XML attribute: gender="F"
    m = re.search(r'gender\s*=\s*"([^"]+)"', raw, re.IGNORECASE)
    if m:
        val = m.group(1).upper()
        return "Female" if val in ("F", "FEMALE") else "Male"
    if re.search(r"\b(FEMALE|WOMAN)\b", raw, re.IGNORECASE):
        return "Female"
    return "Male"


def _extract_pincode(raw: str) -> str:
    # XML attribute: pc="560001"
    m = re.search(r'(?:pc|pincode)\s*=\s*"(\d{6})"', raw, re.IGNORECASE)
    if m:
        return m.group(1)
    m = re.search(r"\b(\d{6})\b", raw)
    if m:
        return m.group(1)
    return ""


def _strip_name_prefix(line: str) -> str:
    value = (line or "").strip()
    if not value:
        return ""

    match = _NAME_LABEL_RE.search(value)
    if match:
        value = match.group(1).strip()

    value = re.sub(r"(?i)\b(?:s/?o|d/?o|w/?o|c/?o|son of|daughter of|wife of|husband of)\b.*$", "", value)
    value = re.sub(r"\s+", " ", value).strip(" -:;,.[]()")
    return value


def _is_likely_name(candidate: str) -> bool:
    if not candidate:
        return False

    clean = candidate.strip()
    if len(clean) < 3:
        return False
    if re.search(r"\d", clean):
        return False
    if _NAME_EXCLUSION_RE.search(clean):
        return False
    if any(w in clean.lower() for w in _SKIP_NAME_WORDS):
        return False

    tokens = re.findall(r"[A-Za-z]+(?:[.'’-][A-Za-z]+)?", clean)
    if len(tokens) < 2:
        return False

    normalized = re.sub(r"[^A-Za-z\s.'’-]", "", clean)
    if not normalized.strip() or len(normalized.strip()) < 3:
        return False
    return True


def _extract_name(lines: List[str], dob: str, raw: str) -> str:
    # XML attribute: name="Kruthin Reddy"
    m = re.search(r'name\s*=\s*"([^"]+)"', raw, re.IGNORECASE)
    if m:
        return m.group(1).strip()

    # First, explicitly labelled names such as “Name: KRUTHIN REDDY”
    for line in lines:
        candidate = _strip_name_prefix(line)
        if _is_likely_name(candidate):
            return candidate

    # Find DOB line index
    dob_idx = -1
    for i, line in enumerate(lines):
        if dob and (dob in line or re.search(r"\b\d{1,2}[/\-]\d{1,2}[/\-]\d{4}\b", line)):
            dob_idx = i
            break
        if re.search(r"\b(DOB|Date of Birth|Birth)\b", line, re.IGNORECASE):
            dob_idx = i
            break

    # Prefer lines immediately above DOB
    search_end = dob_idx if dob_idx > 0 else len(lines)
    for i in range(search_end - 1, -1, -1):
        candidate = _strip_name_prefix(lines[i])
        if _is_likely_name(candidate):
            return candidate

    # Full scan fallback
    for line in lines:
        candidate = _strip_name_prefix(line)
        if _is_likely_name(candidate):
            return candidate
    return ""


def _extract_address(lines: List[str], pincode: str, raw: str) -> str:
    # XML composite: co="...", house="...", street="...", loc="...", dist="..."
    xml_keys = re.findall(
        r'(?:co|house|street|loc|vtc|dist|state)\s*=\s*"([^"]+)"',
        raw, re.IGNORECASE,
    )
    if xml_keys:
        return ", ".join(xml_keys)

    addr_parts: List[str] = []
    collecting = False
    for line in lines:
        if _ADDR_TRIGGERS.search(line):
            collecting = True
        if collecting:
            if _SKIP_ADDR.search(line):
                if addr_parts:
                    break
                continue
            cleaned = re.sub(r"^Address[:\s\-]*", "", line, flags=re.IGNORECASE).strip()
            if cleaned and len(cleaned) > 2:
                addr_parts.append(cleaned)
            if pincode and pincode in line and addr_parts:
                break

    if addr_parts:
        return ", ".join(addr_parts)
    if pincode:
        # fallback: grab ~180 chars before pincode
        idx = raw.find(pincode)
        if idx > 0:
            chunk = raw[max(0, idx - 200): idx + len(pincode)]
            return re.sub(r"\s+", " ", chunk).strip()
    return ""


def parse_aadhaar_fields(raw_text: str, filename: str = "") -> Dict[str, Any]:
    """
    Main field extractor.  Returns a dict compatible with OcrResult.
    """
    lines = _normalise_lines(raw_text)

    aadhaar = _extract_aadhaar_number(raw_text)
    dob     = _extract_dob(raw_text)
    gender  = _extract_gender(raw_text)
    pincode = _extract_pincode(raw_text)
    name    = _extract_name(lines, dob, raw_text)
    address = _extract_address(lines, pincode, raw_text)

    # Name fallback from filename (e.g. "sahana Aadhaar.jpeg")
    if not name and filename:
        clean_fn = re.sub(
            r"(?i)(aadhaar|card|id|document|\.jpeg|\.jpg|\.png|\.pdf|_|-|\d+)",
            " ", filename,
        ).strip()
        if len(clean_fn) >= 3:
            name = clean_fn.title()

    warnings: List[str] = []
    if not aadhaar or not re.fullmatch(r"\d{12}", aadhaar):
        warnings.append("Aadhaar number (12 digits) not clearly identified")
    if not name:
        warnings.append("Name not extracted")
    if not dob:
        warnings.append("DOB not extracted")
    if not pincode or not re.fullmatch(r"\d{6}", pincode):
        warnings.append("6-digit pincode not extracted")

    return {
        "success": True,
        "name": name,
        "aadhaarNumber": aadhaar,
        "dob": dob,
        "gender": gender,
        "address": address,
        "pincode": pincode,
        "extractedText": raw_text,
        "warnings": warnings,
    }


# ════════════════════════════════════════════════════════════════════════════
#  DOCUMENT PROCESSING HELPERS
# ════════════════════════════════════════════════════════════════════════════

def _pdf_text(pdf_bytes: bytes) -> str:
    """Extract embedded text from a PDF using PyMuPDF (fitz)."""
    try:
        import fitz  # noqa: PLC0415
        doc = fitz.open(stream=pdf_bytes, filetype="pdf")
        text = ""
        for page in doc:
            t = page.get_text()
            if t:
                text += t + "\n"
        return text
    except Exception as exc:
        logger.warning(f"PyMuPDF extraction notice: {exc}")
        return ""


def _image_ocr(img_bytes: bytes) -> str:
    """Run EasyOCR on raw image bytes. Returns extracted text."""
    try:
        import numpy as np  # noqa: PLC0415
        from PIL import Image  # noqa: PLC0415

        pil_img = Image.open(io.BytesIO(img_bytes)).convert("RGB")
        img_array = np.array(pil_img)

        reader = get_easyocr_reader()
        if reader is None:
            return ""
        results = reader.readtext(img_array, detail=0)
        return "\n".join(str(r).strip() for r in results if str(r).strip())
    except Exception as exc:
        logger.warning(f"EasyOCR image read notice: {exc}")
        return ""


def _decode_base64(b64_str: str) -> bytes:
    """Decode a base64 string (with or without data-URI prefix)."""
    if "," in b64_str:
        b64_str = b64_str.split(",", 1)[1]
    return base64.b64decode(b64_str.strip())


async def _process_document(
    raw_bytes: bytes, filename: str
) -> tuple[str, str]:
    """
    Returns (extracted_raw_text, engine_name).
    Tries:  1. PyMuPDF text layer (PDFs)
            2. EasyOCR (images / scanned PDFs)
    """
    engine = "none"
    raw_text = ""

    # --- PDF path ---
    if raw_bytes[:4] == b"%PDF":
        raw_text = _pdf_text(raw_bytes)
        if raw_text.strip():
            engine = "pymupdf"
            logger.info(f"PyMuPDF extracted {len(raw_text)} chars from PDF")

    # --- Image / scanned-PDF path ---
    if not raw_text.strip():
        raw_text = _image_ocr(raw_bytes)
        if raw_text.strip():
            engine = "easyocr"
            logger.info(f"EasyOCR extracted {len(raw_text)} chars from image")

    return raw_text, engine


# ════════════════════════════════════════════════════════════════════════════
#  API ENDPOINTS
# ════════════════════════════════════════════════════════════════════════════

@app.get("/api/ocr/health")
async def health():
    return {
        "status": "ok",
        "service": "SOUND Banking OCR Microservice",
        "version": "1.0.0",
        "port": 5002,
    }


@app.post("/api/ocr/parse", response_model=OcrResult)
async def parse_document(
    request: Request,
    file: Optional[UploadFile] = File(None),
):
    """
    Parse an Aadhaar / ID document and return structured fields.

    Accepts either:
      • multipart/form-data  with `file` field
      • application/json     with `fileBase64` (or `documentBase64`) +
                             optional `fileName`
    """
    try:
        raw_bytes = b""
        filename  = ""

        content_type = request.headers.get("content-type", "")

        if "application/json" in content_type:
            body     = await request.json()
            b64      = (
                body.get("fileBase64")
                or body.get("documentBase64")
                or body.get("image_base64")
                or body.get("file")
                or ""
            )
            filename = body.get("fileName") or body.get("filename") or "document.jpg"
            if b64:
                raw_bytes = _decode_base64(b64)
        elif file is not None:
            filename  = file.filename or "document.jpg"
            raw_bytes = await file.read()

        if not raw_bytes:
            return JSONResponse(
                status_code=400,
                content={"success": False, "error": "No document content provided."},
            )

        raw_text, engine = await _process_document(raw_bytes, filename)

        if not raw_text.strip():
            logger.warning("No text extracted from document — returning empty fields")
            return OcrResult(
                success=False,
                warnings=["Could not extract text from the document. "
                          "Ensure it is a clear image or a text-layer PDF."],
                engine="none",
            )

        fields = parse_aadhaar_fields(raw_text, filename)
        fields["engine"] = engine
        return OcrResult(**fields)

    except Exception as exc:
        logger.error(f"OCR parse error: {exc}", exc_info=True)
        return JSONResponse(
            status_code=500,
            content={"success": False, "error": f"OCR parsing failed: {exc}"},
        )


@app.post("/api/ocr/parse-text", response_model=OcrResult)
async def parse_raw_text(body: TextParseRequest):
    """
    Accept raw OCR text (already extracted elsewhere) and return
    parsed Aadhaar fields. Useful for integrating with Java Tika.
    """
    if not body.text.strip():
        return JSONResponse(
            status_code=400,
            content={"success": False, "error": "text is empty"},
        )
    fields = parse_aadhaar_fields(body.text, body.filename or "")
    fields["engine"] = "text-input"
    return OcrResult(**fields)


# ────────────────────────────────────────────────────────────────────────────
if __name__ == "__main__":
    import uvicorn
    uvicorn.run("app:app", host="0.0.0.0", port=5002, reload=True)
