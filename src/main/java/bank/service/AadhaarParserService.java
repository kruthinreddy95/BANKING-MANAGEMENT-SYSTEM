package bank.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;
import java.util.regex.*;

/**
 * Service to parse Aadhaar document data and extract relevant fields
 */
public class AadhaarParserService {
    
    public static class AadhaarData {
        public String aadhaarNumber;
        public String name;
        public String dob;
        public String gender;
        public String address;
        public String pincode;
        public String mobile;
        
        public String toJson() {
            ObjectMapper mapper = new ObjectMapper();
            try {
                return mapper.writeValueAsString(this);
            } catch (Exception e) {
                return "{}";
            }
        }
    }
    
    /**
     * Parse extracted JSON data from Aadhaar document
     */
    public static AadhaarData parseAadhaarJson(String jsonData) throws Exception {
        if (jsonData == null || jsonData.trim().isEmpty()) {
            throw new IllegalArgumentException("JSON data is empty");
        }
        
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(jsonData);
        
        AadhaarData data = new AadhaarData();
        
        // Extract Aadhaar number
        data.aadhaarNumber = extractField(root, new String[]{"aadhaarNumber", "aadhaar_number", "uid", "number"});
        
        // Extract name - look for unlabeled field above DOB
        data.name = extractNameFromDocument(root);
        
        // Extract DOB
        data.dob = extractField(root, new String[]{"dob", "dateOfBirth", "date_of_birth", "birth_date"});
        
        // Extract gender - check for "Female" below DOB, else default to "Male"
        data.gender = extractGender(root);
        
        // Extract address - only keep full address
        data.address = extractField(root, new String[]{"address", "full_address"});
        
        // Extract pincode - must be exactly 6 digits
        data.pincode = extractPincode(data.address, 
            extractField(root, new String[]{"pincode", "postal_code", "zip", "postalCode"}));

        // Extract mobile only when provided as labeled field and 10 digits.
        data.mobile = extractMobileFromJson(root);
        if (data.mobile == null) {
            data.mobile = "N/A";
        }
        
        validateData(data);
        return data;
    }
    
    /**
     * Parse raw text extracted from Aadhaar/Passport document
     * Format:
     * - Aadhaar: XXXX XXXX XXXX (12 digits with spaces)
     * - Name: Text above DOB (no label)
     * - DOB: DD/MM/YYYY
     * - Gender: "Female" below DOB, else "Male"
     * - Address/Pincode: Below gender
     */
    public static AadhaarData parseAadhaarText(String rawText) throws Exception {
        if (rawText == null || rawText.trim().isEmpty()) {
            throw new IllegalArgumentException("Raw text is empty");
        }
        
        AadhaarData data = new AadhaarData();
        String textUpper = rawText.toUpperCase();
        String[] lines = normalizeLines(rawText);

        // Check if rawText contains XML/QR attributes (e.g. <PrintLetterBarcodeData ...>)
        if (rawText.contains("uid=") || rawText.contains("name=") || rawText.contains("PrintLetterBarcodeData") || rawText.contains("<")) {
            Pattern xmlUid = Pattern.compile("(?:uid|aadhaar)=\"(\\d{12})\"");
            Matcher mUid = xmlUid.matcher(rawText);
            if (mUid.find()) data.aadhaarNumber = mUid.group(1);

            Pattern xmlName = Pattern.compile("name=\"([^\"]+)\"");
            Matcher mName = xmlName.matcher(rawText);
            if (mName.find()) data.name = mName.group(1);

            Pattern xmlDob = Pattern.compile("dob=\"([^\"]+)\"");
            Matcher mDob = xmlDob.matcher(rawText);
            if (mDob.find()) data.dob = mDob.group(1);

            Pattern xmlGender = Pattern.compile("gender=\"([^\"]+)\"");
            Matcher mGender = xmlGender.matcher(rawText);
            if (mGender.find()) {
                String g = mGender.group(1);
                data.gender = (g.equalsIgnoreCase("F") || g.equalsIgnoreCase("FEMALE")) ? "Female" : "Male";
            }

            Pattern xmlCo = Pattern.compile("(?:co|house|street|loc|vtc|dist|state)=\"([^\"]+)\"");
            Matcher mCo = xmlCo.matcher(rawText);
            StringBuilder addrSb = new StringBuilder();
            while (mCo.find()) {
                if (addrSb.length() > 0) addrSb.append(", ");
                addrSb.append(mCo.group(1));
            }
            if (addrSb.length() > 0) data.address = addrSb.toString();

            Pattern xmlPc = Pattern.compile("(?:pc|pincode)=\"(\\d{6})\"");
            Matcher mPc = xmlPc.matcher(rawText);
            if (mPc.find()) data.pincode = mPc.group(1);

            Pattern xmlMob = Pattern.compile("(?:m|mobile)=\"(\\d{10})\"");
            Matcher mMob = xmlMob.matcher(rawText);
            if (mMob.find()) data.mobile = mMob.group(1);
        }
        
        // Extract Aadhaar number - format: XXXX XXXX XXXX (12 digits with optional spaces)
        if (data.aadhaarNumber == null) {
            Pattern aadhaarPattern = Pattern.compile("(\\d{4}\\s?\\d{4}\\s?\\d{4})");
            Matcher aadhaarMatcher = aadhaarPattern.matcher(rawText);
            if (aadhaarMatcher.find()) {
                data.aadhaarNumber = aadhaarMatcher.group(1).replaceAll("\\s+", "");
            }
        }
        
        // Extract DOB - format: DD/MM/YYYY or DD-MM-YYYY
        Pattern dobPattern = Pattern.compile("(\\d{1,2}[/-]\\d{1,2}[/-]\\d{4})");
        int dobLineIndex = findFirstMatchingLineIndex(lines, dobPattern);
        if (dobLineIndex >= 0) {
            Matcher dobMatcher = dobPattern.matcher(lines[dobLineIndex]);
            if (dobMatcher.find()) {
                data.dob = dobMatcher.group(1);
            }
        } else {
            Matcher dobMatcher = dobPattern.matcher(rawText);
            if (dobMatcher.find()) {
                data.dob = dobMatcher.group(1);
            }
        }
        
        // Extract name - prefer the line immediately above DOB and skip DOB/date labels
        data.name = extractNameAboveDob(lines, dobLineIndex);
        
        // Extract gender - look for "Female" AFTER DOB, else default to "Male"
        if (data.dob != null) {
            int dobIndex = rawText.indexOf(data.dob);
            int searchStart = dobIndex + data.dob.length();
            String afterDob = rawText.substring(searchStart);
            
            // Look for "Female" or "F" in the next 200 characters
            if (afterDob.length() > 0) {
                String searchText = afterDob.substring(0, Math.min(200, afterDob.length()));
                if (searchText.toUpperCase().contains("FEMALE") || searchText.matches("(?s).*\\bF\\b.*")) {
                    data.gender = "Female";
                } else {
                    data.gender = "Male";
                }
            }
        }
        
        // Default gender if DOB not found
        if (data.gender == null) {
            // Search for Female anywhere in text
            if (textUpper.contains("FEMALE")) {
                data.gender = "Female";
            } else {
                data.gender = "Male";
            }
        }
        
        // Extract address and pincode
        data.address = extractFullAddressFromText(lines, data.dob, data.gender);
        data.pincode = extractPincode(data.address, null);
        data.mobile = extractMobileFromText(rawText);
        if (data.mobile == null) {
            data.mobile = "N/A";
        }

        // Fallback if no clear address block was found.
        if (data.address == null || data.address.trim().isEmpty()) {
            Pattern pincodePattern = Pattern.compile("\\b(\\d{6})\\b");
            Matcher pincodeMatcher = pincodePattern.matcher(rawText);
            if (pincodeMatcher.find()) {
                data.pincode = pincodeMatcher.group(1);
                int pincodeIndex = rawText.indexOf(data.pincode);
                if (pincodeIndex > 0) {
                    int startAddress = Math.max(0, pincodeIndex - 180);
                    int endAddress = Math.min(rawText.length(), pincodeIndex + 40);
                    data.address = rawText.substring(startAddress, endAddress).replaceAll("\\s+", " ").trim();
                }
            }
        }
        
        validateData(data);
        return data;
    }
    
    /**
     * Extract name from document - typically the unlabeled field above DOB
     */
    private static String extractNameFromDocument(JsonNode root) {
        // Check common name field patterns
        String[] nameFields = {"name", "full_name", "fullName", "applicantName", "applicant_name", 
                               "holder_name", "holderName", "account_holder", "accountHolder"};
        
        for (String field : nameFields) {
            if (root.has(field)) {
                String value = root.get(field).asText("").trim();
                if (!value.isEmpty()) {
                    return value;
                }
            }
        }
        
        // Try to find name from array-like structure (common in OCR output)
        if (root.isArray()) {
            for (JsonNode node : root) {
                String text = node.asText("").trim();
                if (text.length() > 3 && text.matches("[A-Za-z\\s]+")) {
                    return text;
                }
            }
        }
        
        return null;
    }

    private static String[] normalizeLines(String text) {
        return text.replace('\r', '\n').split("\\n+");
    }

    private static int findFirstMatchingLineIndex(String[] lines, Pattern pattern) {
        if (lines == null) {
            return -1;
        }

        for (int i = 0; i < lines.length; i++) {
            if (pattern.matcher(lines[i]).find()) {
                return i;
            }
        }
        return -1;
    }

    private static String extractNameAboveDob(String[] lines, int dobLineIndex) {
        if (lines == null || lines.length == 0) {
            return null;
        }

        int searchEnd = dobLineIndex >= 0 ? dobLineIndex : lines.length;
        for (int i = searchEnd - 1; i >= 0; i--) {
            String candidate = cleanupNameCandidate(lines[i]);
            if (isLikelyNameLine(candidate)) {
                return candidate;
            }
        }

        return null;
    }

    private static String cleanupNameCandidate(String line) {
        if (line == null) {
            return null;
        }

        String cleaned = line.trim();
        cleaned = cleaned.replaceFirst("(?i)^\\s*(?:name|customer\\s*name|holder\\s*name|applicant\\s*name)\\s*[:\\-]?\\s*", "");
        cleaned = cleaned.replaceFirst("(?i)\\s+(?:s/?o|d/?o|w/?o|c/?o|son of|daughter of|wife of|husband of)\\b.*$", "");
        cleaned = cleaned.replaceAll("[^A-Za-z\\s.'’-]", " ").replaceAll("\\s+", " ").trim();
        return cleaned.isEmpty() ? null : cleaned;
    }

    private static boolean isLikelyNameLine(String line) {
        if (line == null) {
            return false;
        }

        String trimmed = line.trim();
        if (trimmed.length() < 3) {
            return false;
        }

        String upper = trimmed.toUpperCase();
        if (upper.contains("DOB") || upper.contains("DATE OF BIRTH") || upper.contains("GENDER") ||
            upper.contains("UID") || upper.contains("AADHAAR") || upper.contains("ADDRESS") ||
            upper.contains("PINCODE") || upper.contains("PHONE") || upper.contains("MOBILE") ||
            upper.contains("GOVERNMENT") || upper.contains("INDIA") || upper.contains("AUTHORITY")) {
            return false;
        }

        if (trimmed.matches(".*\\d.*")) {
            return false;
        }

        if (trimmed.matches("(?i).*\\b(?:father|mother|husband|wife|son|daughter)\\b.*")) {
            return false;
        }

        String normalized = trimmed.replaceAll("[^A-Za-z\\s.'’-]", " ").trim();
        if (normalized.isEmpty()) {
            return false;
        }

        String[] tokens = normalized.split("\\s+");
        return tokens.length >= 2 && normalized.matches(".*[A-Za-z].*");
    }
    
    /**
     * Extract gender - check for "Female" first, default to "Male"
     */
    private static String extractGender(JsonNode root) {
        String[] genderFields = {"gender", "sex", "gender_type", "genderType"};
        
        for (String field : genderFields) {
            if (root.has(field)) {
                String value = root.get(field).asText("").trim().toUpperCase();
                if (value.contains("FEMALE") || value.contains("F")) {
                    return "Female";
                }
                if (value.contains("MALE") || value.contains("M")) {
                    return "Male";
                }
            }
        }
        
        // Check if full JSON contains "Female" anywhere
        if (root.toString().toUpperCase().contains("FEMALE")) {
            return "Female";
        }
        
        return "Male"; // Default
    }
    
    /**
     * Extract pincode - must be exactly 6 digits
     */
    private static String extractPincode(String address, String pincode) {
        // Try provided pincode first if it's 6 digits
        if (pincode != null && pincode.matches("\\d{6}")) {
            return pincode;
        }
        
        // Extract from address - find first 6 consecutive digits
        if (address != null) {
            Pattern pattern = Pattern.compile("\\b(\\d{6})\\b");
            Matcher matcher = pattern.matcher(address);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        
        return null;
    }
    
    /**
     * Extract a field from JSON using multiple possible field names
     */
    private static String extractField(JsonNode root, String[] possibleFields) {
        for (String field : possibleFields) {
            if (root.has(field)) {
                JsonNode node = root.get(field);
                if (!node.isNull()) {
                    return node.asText("").trim();
                }
            }
        }
        return null;
    }

    private static String extractMobileFromJson(JsonNode root) {
        String[] possibleFields = {
            "mobile", "mobile_no", "mobileNo", "mobileNumber", "mobile_number",
            "phone", "phone_no", "phoneNo", "phoneNumber", "contact", "contact_number"
        };

        String candidate = extractField(root, possibleFields);
        if (candidate == null || candidate.trim().isEmpty()) {
            return null;
        }

        return normalizeMobileDigits(candidate);
    }

    private static String extractMobileFromText(String rawText) {
        if (rawText == null || rawText.isEmpty()) {
            return null;
        }

        String normalizedText = rawText.replace('\n', ' ').replace('\r', ' ');

        // Try multiple common labels seen in Aadhaar OCR outputs.
        Pattern labeledPattern = Pattern.compile(
            "(?i)\\b(?:mobile(?:\\s*no|\\s*number)?|mob|phone(?:\\s*no|\\s*number)?|contact(?:\\s*no|\\s*number)?)\\b\\s*[:\\-]?\\s*([+]?\\d[\\d\\s-]{7,20})"
        );
        Matcher labeledMatcher = labeledPattern.matcher(normalizedText);
        while (labeledMatcher.find()) {
            String normalized = normalizeMobileDigits(labeledMatcher.group(1));
            if (normalized != null) {
                return normalized;
            }
        }

        return null;
    }

    private static String normalizeMobileDigits(String value) {
        if (value == null) {
            return null;
        }

        String digits = value.replaceAll("\\D", "");
        if (digits.length() == 10) {
            return digits;
        }

        if (digits.length() == 12 && digits.startsWith("91")) {
            return digits.substring(2);
        }

        if (digits.length() == 11 && digits.startsWith("0")) {
            return digits.substring(1);
        }

        return null;
    }

    private static String extractFullAddressFromText(String[] lines, String dob, String gender) {
        if (lines == null || lines.length == 0) {
            return null;
        }

        int start = -1;
        for (int i = 0; i < lines.length; i++) {
            String cleaned = lines[i] == null ? "" : lines[i].trim();
            if (cleaned.isEmpty()) {
                continue;
            }

            String upper = cleaned.toUpperCase();
            if (upper.startsWith("ADDRESS") || upper.contains("ADDRESS:")) {
                start = i;
                break;
            }
        }

        if (start < 0 && dob != null) {
            for (int i = 0; i < lines.length; i++) {
                if (lines[i] != null && lines[i].contains(dob)) {
                    start = i + 1;
                    break;
                }
            }
        }

        if (start < 0 && gender != null) {
            for (int i = 0; i < lines.length; i++) {
                String upper = lines[i] == null ? "" : lines[i].toUpperCase();
                if (("FEMALE".equalsIgnoreCase(gender) && upper.contains("FEMALE")) ||
                    ("MALE".equalsIgnoreCase(gender) && upper.contains("MALE"))) {
                    start = i + 1;
                    break;
                }
            }
        }

        if (start < 0) {
            return null;
        }

        StringBuilder address = new StringBuilder();
        for (int i = start; i < lines.length; i++) {
            String line = lines[i] == null ? "" : lines[i].trim();
            if (line.isEmpty()) {
                if (address.length() > 0) {
                    break;
                }
                continue;
            }

            String upper = line.toUpperCase();
            if (upper.contains("DOB") || upper.contains("DATE OF BIRTH") || upper.contains("VID") ||
                upper.contains("ENROLLMENT") || upper.contains("WWW.UIDAI") || upper.contains("HELP") ||
                upper.contains("GOVERNMENT OF INDIA")) {
                if (address.length() > 0) {
                    break;
                }
                continue;
            }

            String cleaned = line.replaceFirst("(?i)^ADDRESS\\s*[:\\-]?\\s*", "").trim();
            if (cleaned.isEmpty()) {
                continue;
            }

            if (address.length() > 0) {
                address.append(", ");
            }
            address.append(cleaned);

            if (cleaned.matches(".*\\b\\d{6}\\b.*") && address.length() > 20) {
                break;
            }
        }

        String result = address.toString().replaceAll("\\s+", " ").trim();
        return result.isEmpty() ? null : result;
    }
    
    /**
     * Extract address and remove district, mandal, state
     * Keep only: street address and pincode
     */
    public static String extractCleanAddress(String fullAddress) {
        if (fullAddress == null || fullAddress.isEmpty()) {
            return null;
        }
        
        String cleaned = fullAddress;
        
        // Remove common district, state, mandal patterns
        String[] patterns = {
            "(?i)\\b(District|District|Dist|Taluk|Mandal|State|Str|Street)\\s+.*",
            "(?i)\\b(District|Dist)\\b[,\\s]*.*",
            "(?i)\\bState\\b[,\\s]*.*",
            "(?i)\\b(Taluk|Mandal)\\b[,\\s]*.*",
            "(?i)\\d{6}[,\\s]*.*" // Everything after pincode
        };
        
        for (String pattern : patterns) {
            cleaned = cleaned.replaceAll(pattern, "").trim();
        }
        
        return cleaned.isEmpty() ? null : cleaned;
    }
    
    /**
     * Validate extracted data - more lenient to allow partial extractions
     */
    private static void validateData(AadhaarData data) throws IllegalArgumentException {
        List<String> warnings = new ArrayList<>();
        
        if (data.aadhaarNumber == null || !data.aadhaarNumber.matches("\\d{12}")) {
            warnings.add("Aadhaar number (12 digits) not clearly identified");
        }
        
        if (data.name == null || data.name.isEmpty()) {
            warnings.add("Name not extracted");
        }
        
        if (data.dob == null || data.dob.isEmpty()) {
            warnings.add("DOB not extracted");
        }
        
        if (data.pincode == null || !data.pincode.matches("\\d{6}")) {
            warnings.add("6-digit pincode not extracted");
        }
        
        // Log warnings for debugging (don't throw exception for missing optional fields)
        if (!warnings.isEmpty()) {
            System.err.println("Extraction warnings: " + String.join(", ", warnings));
        }
    }
    
    /**
     * Parse XML Aadhaar data (for XML format files)
     */
    public static AadhaarData parseXmlAadhaarData(String xmlContent) throws Exception {
        // This would use XML parsing logic
        // For now, convert to JSON and parse
        // XML parsing would be implemented here
        throw new UnsupportedOperationException("XML parsing to be implemented");
    }
    
    /**
     * Extract data from OCR text (for image/PDF formats)
     */
    public static AadhaarData parseFromOcrText(String ocrText) throws Exception {
        if (ocrText == null || ocrText.trim().isEmpty()) {
            throw new IllegalArgumentException("OCR text is empty");
        }
        
        AadhaarData data = new AadhaarData();
        String[] lines = normalizeLines(ocrText);
        
        // Aadhaar number - usually 12 digits or UID
        Pattern aadhaarPattern = Pattern.compile("(?:UID|Aadhaar|ID)\\s*[:\\-]?\\s*(\\d{12})");
        for (String line : lines) {
            Matcher m = aadhaarPattern.matcher(line);
            if (m.find()) {
                data.aadhaarNumber = m.group(1);
                break;
            }
        }
        
        // Name - line immediately above DOB, with a fallback to the first likely name line
        int dobLineIndex = findFirstMatchingLineIndex(lines, Pattern.compile("(\\d{1,2}[/\\-]\\d{1,2}[/\\-]\\d{4})"));
        data.name = extractNameAboveDob(lines, dobLineIndex);
        if (data.name == null) {
            for (String line : lines) {
                String cleaned = cleanupNameCandidate(line);
                if (isLikelyNameLine(cleaned)) {
                    data.name = cleaned;
                    break;
                }
            }
        }
        
        // DOB - date pattern
        Pattern dobPattern = Pattern.compile("(\\d{1,2}[/\\-]\\d{1,2}[/\\-]\\d{4})");
        for (String line : lines) {
            Matcher m = dobPattern.matcher(line);
            if (m.find()) {
                data.dob = normalizeDateFormat(m.group(1));
                break;
            }
        }
        
        // Gender - check for M/F or Male/Female
        for (String line : lines) {
            if (line.matches("(?i).*female.*")) {
                data.gender = "Female";
                break;
            } else if (line.matches("(?i).*male.*")) {
                data.gender = "Male";
                break;
            }
        }
        if (data.gender == null) data.gender = "Male";
        
        // Address and pincode
        StringBuilder addressBuilder = new StringBuilder();
        for (String line : lines) {
            String cleaned = line.trim();
            if (!cleaned.isEmpty() && !cleaned.matches(".*\\d{12}.*") && 
                !cleaned.matches("(?i).*UID.*") && !cleaned.matches("(?i).*Aadhaar.*")) {
                addressBuilder.append(cleaned).append(" ");
            }
        }
        data.address = addressBuilder.toString().trim();
        
        // Extract pincode from address
        Pattern pincodePattern = Pattern.compile("\\b(\\d{6})\\b");
        Matcher m = pincodePattern.matcher(data.address != null ? data.address : "");
        if (m.find()) {
            data.pincode = m.group(1);
        }

        data.mobile = extractMobileFromText(ocrText);
        if (data.mobile == null) {
            data.mobile = "N/A";
        }
        
        validateData(data);
        return data;
    }
    
    /**
     * Normalize date format to YYYY-MM-DD
     */
    private static String normalizeDateFormat(String date) {
        if (date == null) return null;
        
        // Handle DD/MM/YYYY
        Pattern p1 = Pattern.compile("(\\d{1,2})/(\\d{1,2})/(\\d{4})");
        Matcher m1 = p1.matcher(date);
        if (m1.find()) {
            String day = String.format("%02d", Integer.parseInt(m1.group(1)));
            String month = String.format("%02d", Integer.parseInt(m1.group(2)));
            String year = m1.group(3);
            return year + "-" + month + "-" + day;
        }
        
        // Handle MM/DD/YYYY
        Pattern p2 = Pattern.compile("(\\d{1,2})-(\\d{1,2})-(\\d{4})");
        Matcher m2 = p2.matcher(date);
        if (m2.find()) {
            String day = String.format("%02d", Integer.parseInt(m2.group(1)));
            String month = String.format("%02d", Integer.parseInt(m2.group(2)));
            String year = m2.group(3);
            return year + "-" + month + "-" + day;
        }
        
        return date;
    }
}