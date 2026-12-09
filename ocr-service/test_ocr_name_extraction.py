import unittest

from app import parse_aadhaar_fields


class OcrNameExtractionTests(unittest.TestCase):
    def test_extracts_name_from_labelled_name_line(self):
        raw = """Unique Identification Authority of India
Name: KRUTHIN REDDY
DOB: 05/11/1990
Gender: Male
Address: 12, Main Road, Bengaluru, Karnataka
Pin Code: 560001"""

        result = parse_aadhaar_fields(raw)
        self.assertEqual(result["name"], "KRUTHIN REDDY")

    def test_extracts_name_from_above_dob_without_label(self):
        raw = """Government of India
KRUTHIN REDDY
05/11/1990
Male
House No 12, Bengaluru, Karnataka 560001"""

        result = parse_aadhaar_fields(raw)
        self.assertEqual(result["name"], "KRUTHIN REDDY")


if __name__ == "__main__":
    unittest.main()
