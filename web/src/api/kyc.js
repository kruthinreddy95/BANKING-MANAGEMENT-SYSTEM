import { request } from './client';

/**
 * OCR Document Parsing — dedicated OCR Microservice (port 5002)
 * Primary engine : Java Tika (text PDFs)
 * Secondary engine: OCR Microservice with EasyOCR + PyMuPDF (images / scanned PDFs)
 */
export async function parseDocument(fileName, fileBase64) {
  let combined = {
    success: true,
    name: '',
    aadhaarNumber: '',
    dob: '',
    gender: 'Male',
    address: '',
    pincode: '',
    extractedText: '',
  };

  // 1. Primary Engine: Java JDK Backend (Apache Tika + AadhaarParserService)
  try {
    const javaRes = await request('/api/ocr/parse', {
      method: 'POST',
      body: JSON.stringify({ fileName, fileBase64 }),
    });
    if (javaRes && javaRes.success) {
      combined = { ...combined, ...javaRes };
      if (combined.name || combined.aadhaarNumber || combined.dob || combined.address) {
        return combined;
      }
    }
  } catch (err) {
    console.warn('Java JDK OCR backend notice:', err);
  }

  // 2. Fallback: Dedicated OCR Microservice (EasyOCR + PyMuPDF, port 5002)
  try {
    const ocrRes = await request('/ocr-api/api/ocr/parse', {
      method: 'POST',
      body: JSON.stringify({ fileName, fileBase64 }),
    });
    if (ocrRes && ocrRes.success) {
      if (!combined.name && ocrRes.name) combined.name = ocrRes.name;
      if (!combined.aadhaarNumber && ocrRes.aadhaarNumber) combined.aadhaarNumber = ocrRes.aadhaarNumber;
      if (!combined.dob && ocrRes.dob) combined.dob = ocrRes.dob;
      if ((!combined.gender || combined.gender === 'Male') && ocrRes.gender) combined.gender = ocrRes.gender;
      if (!combined.address && ocrRes.address) combined.address = ocrRes.address;
      if (!combined.pincode && ocrRes.pincode) combined.pincode = ocrRes.pincode;
      if (!combined.extractedText && ocrRes.extractedText) combined.extractedText = ocrRes.extractedText;
    }
  } catch (err) {
    console.warn('OCR microservice notice:', err);
  }

  return combined;
}

/**
 * Crops and extracts face portrait from document or photo
 */
export async function cropFace(imageBase64) {
  return request('/ai-api/face/crop', {
    method: 'POST',
    body: JSON.stringify({ image_base64: imageBase64 }),
  });
}

/**
 * 1:1 Face Verification & Cosine Similarity using InsightFace ArcFace
 */
export async function compareFaces(file1Base64, file2Base64, threshold = 0.40) {
  return request('/ai-api/face/compare', {
    method: 'POST',
    body: JSON.stringify({
      file1_base64: file1Base64,
      file2_base64: file2Base64,
      threshold,
    }),
  });
}

/**
 * Enroll user face biometric in InsightFace Vault
 */
export async function registerFace(userId, imageBase64) {
  return request('/ai-api/face/register', {
    method: 'POST',
    body: JSON.stringify({ user_id: userId, image_base64: imageBase64 }),
  });
}

/**
 * 1:N Facial Recognition Authentication or 1:1 if userId specified
 */
export async function authenticateFace(imageBase64, userId = null, threshold = 0.40) {
  return request('/ai-api/face/authenticate', {
    method: 'POST',
    body: JSON.stringify({
      user_id: userId,
      image_base64: imageBase64,
      threshold,
    }),
  });
}

/**
 * Liveness & Anti-spoofing verification
 */
export async function verifyLiveness(imageBase64) {
  return request('/ai-api/liveness/verify', {
    method: 'POST',
    body: JSON.stringify({ image_base64: imageBase64 }),
  });
}

/**
 * Detect embedded photo & signature in document via YOLO
 */
export async function detectDocumentImages(imageBase64) {
  return request('/ai-api/document/detect-image', {
    method: 'POST',
    body: JSON.stringify({ image_base64: imageBase64 }),
  });
}

/**
 * Health check for AI Microservice
 */
export async function checkAiStatus() {
  try {
    const res = await request('/ai-api/health');
    return { ok: true, data: res };
  } catch (err) {
    return { ok: false, error: err.message };
  }
}

/**
 * Aadhaar OTP verification
 */
export async function verifyAadhaar(aadhaarNumber, otp) {
  return request('/api/kyc/verify-aadhaar', {
    method: 'POST',
    body: JSON.stringify({ aadhaarNumber, otp }),
  });
}
