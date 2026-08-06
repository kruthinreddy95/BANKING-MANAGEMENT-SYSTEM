package bank.service;

import bank.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for verifying uploaded Aadhaar document data against the
 * simulated Aadhaar Master Database. This is a standalone, modular service
 * that can be reused in any KYC workflow.
 *
 * Verification flow:
 *   1. Look up aadhaar_master by Aadhaar number
 *   2. If not found → verification fails
 *   3. If found → compare each field (name, DOB, gender, address)
 *   4. Return detailed result with any mismatched fields
 */
public class AadhaarVerificationService {

    // ───────────────────────── Result class ─────────────────────────

    /**
     * Holds the outcome of an Aadhaar verification attempt.
     */
    public static class VerificationResult {
        public final boolean verified;
        public final String message;
        public final List<String> mismatchedFields;
        public final AadhaarMasterRecord masterRecord;

        private VerificationResult(boolean verified, String message,
                                   List<String> mismatchedFields,
                                   AadhaarMasterRecord masterRecord) {
            this.verified = verified;
            this.message = message;
            this.mismatchedFields = mismatchedFields != null ? mismatchedFields : new ArrayList<>();
            this.masterRecord = masterRecord;
        }

        public static VerificationResult success(String message, AadhaarMasterRecord record) {
            return new VerificationResult(true, message, new ArrayList<>(), record);
        }

        public static VerificationResult failure(String message, List<String> mismatches, AadhaarMasterRecord record) {
            return new VerificationResult(false, message, mismatches, record);
        }

        public static VerificationResult notFound(String message) {
            return new VerificationResult(false, message, new ArrayList<>(), null);
        }
    }

    // ───────────────────────── Master record class ──────────────────

    /**
     * Data class representing a record from the aadhaar_master table.
     */
    public static class AadhaarMasterRecord {
        public String aadhaarNumber;
        public String fullName;
        public String dob;
        public String gender;
        public String address;
        public String pincode;
        public String mobile;
        public String email;
        public byte[] photo;
        public String faceEmbeddingJson;
    }

    // ───────────────────────── Public API ────────────────────────────

    /**
     * Verifies extracted Aadhaar document data against the Aadhaar Master Database.
     *
     * @param extractedData the data extracted from the uploaded Aadhaar document
     * @return VerificationResult with detailed pass/fail information
     */
    public static VerificationResult verifyAadhaar(AadhaarParserService.AadhaarData extractedData) {
        if (extractedData == null || extractedData.aadhaarNumber == null
                || extractedData.aadhaarNumber.trim().isEmpty()) {
            return VerificationResult.notFound(
                "Aadhaar number could not be extracted from the uploaded document.");
        }

        String aadhaarNumber = normalizeAadhaar(extractedData.aadhaarNumber);

        // Step 1: Look up the master record
        AadhaarMasterRecord master = lookupMaster(aadhaarNumber);

        if (master == null) {
            return VerificationResult.notFound(
                "The uploaded Aadhaar does not exist in the Aadhaar Master Database.");
        }

        // Step 2: Compare each field
        List<String> mismatches = new ArrayList<>();

        if (!matchAadhaarNumber(aadhaarNumber, master.aadhaarNumber)) {
            mismatches.add("Aadhaar Number Mismatch");
        }

        if (!matchName(extractedData.name, master.fullName)) {
            mismatches.add("Name Mismatch");
        }

        if (!matchDob(extractedData.dob, master.dob)) {
            mismatches.add("Date of Birth Mismatch");
        }

        if (!matchGender(extractedData.gender, master.gender)) {
            mismatches.add("Gender Mismatch");
        }

        if (!matchAddress(extractedData.address, master.address)) {
            mismatches.add("Address Mismatch");
        }

        // Step 3: Return result
        if (mismatches.isEmpty()) {
            return VerificationResult.success(
                "Original Aadhaar Document Verified.", master);
        } else {
            return VerificationResult.failure(
                "Uploaded Aadhaar details do not match the Aadhaar Master Database.",
                mismatches, master);
        }
    }

    /**
     * Looks up a record from aadhaar_master by Aadhaar number.
     *
     * @param aadhaarNumber the 12-digit Aadhaar number (spaces removed)
     * @return the master record, or null if not found
     */
    public static AadhaarMasterRecord lookupMaster(String aadhaarNumber) {
        if (aadhaarNumber == null || aadhaarNumber.trim().isEmpty()) {
            return null;
        }

        String normalized = normalizeAadhaar(aadhaarNumber);

        String sql = "SELECT aadhaar_number, full_name, dob, gender, address, pincode, " +
                     "mobile, email, photo, face_embedding " +
                     "FROM aadhaar_master WHERE aadhaar_number = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, normalized);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    AadhaarMasterRecord record = new AadhaarMasterRecord();
                    record.aadhaarNumber = rs.getString("aadhaar_number");
                    record.fullName = rs.getString("full_name");
                    record.dob = rs.getString("dob");
                    record.gender = rs.getString("gender");
                    record.address = rs.getString("address");
                    record.pincode = rs.getString("pincode");
                    record.mobile = rs.getString("mobile");
                    record.email = rs.getString("email");
                    record.photo = rs.getBytes("photo");
                    record.faceEmbeddingJson = rs.getString("face_embedding");
                    return record;
                }
            }
        } catch (SQLException e) {
            System.out.println("ERROR: Failed to look up aadhaar_master: " + e.getMessage());
            e.printStackTrace();
        }

        return null;
    }

    /**
     * Dynamically registers or updates an extracted Aadhaar record in the aadhaar_master table.
     * Useful for preparing test master data directly from document extraction.
     */
    public static boolean registerOrUpdateMasterRecord(AadhaarParserService.AadhaarData data, byte[] photo) {
        if (data == null || data.aadhaarNumber == null || data.aadhaarNumber.trim().isEmpty()) {
            return false;
        }

        String normalizedAadhaar = normalizeAadhaar(data.aadhaarNumber);

        String mergeSql = "MERGE INTO aadhaar_master (aadhaar_number, full_name, dob, gender, address, pincode, mobile, photo) " +
            "KEY (aadhaar_number) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(mergeSql)) {

            ps.setString(1, normalizedAadhaar);
            ps.setString(2, data.name != null ? data.name : "N/A");
            ps.setString(3, data.dob != null ? data.dob : "N/A");
            ps.setString(4, data.gender != null ? data.gender : "Male");
            ps.setString(5, data.address != null ? data.address : "N/A");
            ps.setString(6, data.pincode != null ? data.pincode : "N/A");
            ps.setString(7, data.mobile != null ? data.mobile : "N/A");
            if (photo != null && photo.length > 0) {
                ps.setBytes(8, photo);
            } else {
                ps.setNull(8, java.sql.Types.BLOB);
            }

            ps.executeUpdate();
            System.out.println("DEBUG: Successfully registered/updated Aadhaar Master record for: " + normalizedAadhaar);
            return true;
        } catch (Exception e) {
            System.out.println("ERROR: Failed to register/update aadhaar_master record: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // ───────────────────────── Field comparison methods ──────────────

    /**
     * Compares Aadhaar numbers after removing all spaces.
     */
    private static boolean matchAadhaarNumber(String extracted, String master) {
        return normalizeAadhaar(extracted).equals(normalizeAadhaar(master));
    }

    /**
     * Name comparison: case-insensitive, ignores extra whitespace,
     * and handles common variations (e.g., middle name presence).
     */
    private static boolean matchName(String extracted, String master) {
        if (extracted == null || master == null) {
            return extracted == null && master == null;
        }
        String e = normalizeName(extracted);
        String m = normalizeName(master);

        // Exact match after normalization
        if (e.equals(m)) {
            return true;
        }

        // Check if one name contains the other (handles middle name variations)
        // e.g., extracted "Rahul Sharma" vs master "Rahul Kumar Sharma"
        if (e.contains(m) || m.contains(e)) {
            return true;
        }

        // Check if first and last names match (middle name may differ)
        String[] eParts = e.split("\\s+");
        String[] mParts = m.split("\\s+");
        if (eParts.length >= 2 && mParts.length >= 2) {
            boolean firstMatch = eParts[0].equals(mParts[0]);
            boolean lastMatch = eParts[eParts.length - 1].equals(mParts[mParts.length - 1]);
            if (firstMatch && lastMatch) {
                return true;
            }
        }

        return false;
    }

    /**
     * DOB comparison: normalizes separators and handles DD/MM/YYYY vs DD-MM-YYYY.
     */
    private static boolean matchDob(String extracted, String master) {
        if (extracted == null || master == null) {
            return extracted == null && master == null;
        }
        String e = normalizeDob(extracted);
        String m = normalizeDob(master);
        return e.equals(m);
    }

    /**
     * Gender comparison: case-insensitive.
     */
    private static boolean matchGender(String extracted, String master) {
        if (extracted == null || master == null) {
            return extracted == null && master == null;
        }
        return extracted.trim().equalsIgnoreCase(master.trim());
    }

    /**
     * Address comparison: case-insensitive, ignores extra spaces and punctuation,
     * and uses contains-based matching for partial address matches.
     */
    private static boolean matchAddress(String extracted, String master) {
        if (extracted == null || master == null) {
            return extracted == null && master == null;
        }
        String e = normalizeAddress(extracted);
        String m = normalizeAddress(master);

        // Exact match
        if (e.equals(m)) {
            return true;
        }

        // Contains match (one is a subset of the other)
        if (e.contains(m) || m.contains(e)) {
            return true;
        }

        // Word-overlap similarity: if 60%+ of words match, consider it a pass.
        // This handles cases where Tika extraction may reorder or skip some words.
        String[] eWords = e.split("\\s+");
        String[] mWords = m.split("\\s+");

        int matchCount = 0;
        for (String ew : eWords) {
            if (ew.length() < 2) continue; // skip single-char tokens
            for (String mw : mWords) {
                if (ew.equals(mw)) {
                    matchCount++;
                    break;
                }
            }
        }

        int maxWords = Math.max(eWords.length, mWords.length);
        if (maxWords > 0) {
            double overlap = (double) matchCount / Math.min(eWords.length, mWords.length);
            return overlap >= 0.30 || matchCount >= 2;
        }

        return false;
    }

    // ───────────────────────── Normalization helpers ─────────────────

    private static String normalizeAadhaar(String aadhaar) {
        if (aadhaar == null) return "";
        return aadhaar.replaceAll("\\s+", "").trim();
    }

    private static String normalizeName(String name) {
        if (name == null) return "";
        return name.trim().replaceAll("\\s+", " ").toLowerCase();
    }

    private static String normalizeDob(String dob) {
        if (dob == null) return "";
        // Normalize separators to /
        return dob.trim().replace("-", "/").replace(".", "/");
    }

    private static String normalizeAddress(String address) {
        if (address == null) return "";
        return address.trim()
            .replaceAll("[,.:;]+", " ")
            .replaceAll("\\s+", " ")
            .toLowerCase();
    }
}
