package bank.model;

public class User {
    private String userId;
    private String name;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String dateOfBirth;
    private String gender;
    private String address;
    private String pincode;
    private String district;
    private String state;
    private String nationality;
    private String accountNumber;
    private double balance;
    private String debitCardNumber;
    private String cardExpiry;
    private String cvv;
    private int documentId;
    private String documentPath;
    private String uploadedAt;

    // Default Constructor
    public User() {
    }

    // Parameterized Constructor
    public User(String userId, String name, String email, String phone, 
                String dateOfBirth, String gender, String address, String pincode, 
                String accountNumber, double balance, String debitCardNumber,
                String cardExpiry, String cvv, int documentId, String documentPath, String uploadedAt) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.address = address;
        this.pincode = pincode;
        this.accountNumber = accountNumber;
        this.balance = balance;
        this.debitCardNumber = debitCardNumber;
        this.cardExpiry = cardExpiry;
        this.cvv = cvv;
        this.documentId = documentId;
        this.documentPath = documentPath;
        this.uploadedAt = uploadedAt;
    }

    // Getters
    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getDateOfBirth() {
        return dateOfBirth;
    }

    public String getGender() {
        return gender;
    }

    public String getAddress() {
        return address;
    }

    public String getPincode() {
        return pincode;
    }

    public String getDistrict() {
        return district;
    }

    public String getState() {
        return state;
    }

    public String getNationality() {
        return nationality;
    }
    
    public int getDocumentId() {
        return documentId;
    }
    
    public String getDocumentPath() {
        return documentPath;
    }
    
    public String getUploadedAt() {
        return uploadedAt;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public double getBalance() {
        return balance;
    }

    public String getDebitCardNumber() {
        return debitCardNumber;
    }

    public String getCardExpiry() {
        return cardExpiry;
    }

    public String getCvv() {
        return cvv;
    }

    // Setters
    public void setUserId(String userId) {
        this.userId = userId;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setDateOfBirth(String dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public void setPincode(String pincode) {
        this.pincode = pincode;
    }

    public void setNationality(String nationality) {
        this.nationality = nationality;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public void setState(String state) {
        this.state = state;
    }
    
    public void setDocumentId(int documentId) {
        this.documentId = documentId;
    }
    
    public void setDocumentPath(String documentPath) {
        this.documentPath = documentPath;
    }
    
    public void setUploadedAt(String uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public void setBalance(double balance) {
        this.balance = balance;
    }

    public void setDebitCardNumber(String debitCardNumber) {
        this.debitCardNumber = debitCardNumber;
    }

    public void setCardExpiry(String cardExpiry) {
        this.cardExpiry = cardExpiry;
    }

    public void setCvv(String cvv) {
        this.cvv = cvv;
    }

    // Utility Methods
    public String getFullName() {
        if (firstName != null && lastName != null) {
            return firstName + " " + lastName;
        }
        return name != null ? name : "";
    }

    public String getFormattedBalance() {
        return String.format("₹%.2f", balance);
    }

    public String getFormattedDebitCard() {
        // Format debit card number with spaces after every 4 digits
        if (debitCardNumber != null && debitCardNumber.length() == 15) {
            return String.format("%s %s %s %s", 
                debitCardNumber.substring(0, 4),
                debitCardNumber.substring(4, 8),
                debitCardNumber.substring(8, 12),
                debitCardNumber.substring(12)
            );
        }
        return debitCardNumber;
    }

    public boolean updateBalance(double amount) {
        if (balance + amount >= 0) {
            balance += amount;
            return true;
        }
        return false;
    }

    // Override toString() method
    @Override
    public String toString() {
        return "User{" +
                "userId='" + userId + '\'' +
                ", firstName='" + firstName + '\'' +
                ", lastName='" + lastName + '\'' +
                ", email='" + email + '\'' +
                ", phone='" + phone + '\'' +
                ", dateOfBirth='" + dateOfBirth + '\'' +
                ", gender='" + gender + '\'' +
                ", nationality='" + nationality + '\'' +
                ", address='" + address + '\'' +
                ", pincode='" + pincode + '\'' +
                ", district='" + district + '\'' +
                ", state='" + state + '\'' +
                ", accountNumber='" + accountNumber + '\'' +
                ", balance=" + balance +
                ", debitCardNumber='" + debitCardNumber + '\'' +
                ", cardExpiry='" + cardExpiry + '\'' +
                ", cvv='" + cvv + '\'' +
                '}';
    }

    // Override equals() method
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return userId != null && userId.equals(user.userId);
    }

    // Override hashCode() method
    @Override
    public int hashCode() {
        return userId != null ? userId.hashCode() : 0;
    }

    // Validation Methods
    public boolean isValidEmail() {
        return email != null && email.matches("^[A-Za-z0-9+_.-]+@(.+)$");
    }

    public boolean isValidPhone() {
        return phone != null && phone.matches("\\d{10}");
    }

    public boolean isValidPincode() {
        return pincode != null && pincode.matches("\\d{6}");
    }

    // Builder pattern for creating User objects
    public static class UserBuilder {
        private User user;

        public UserBuilder() {
            user = new User();
        }

        public UserBuilder withUserId(String userId) {
            user.setUserId(userId);
            return this;
        }

        public UserBuilder withFirstName(String firstName) {
            user.setFirstName(firstName);
            return this;
        }

        public UserBuilder withLastName(String lastName) {
            user.setLastName(lastName);
            return this;
        }

        public UserBuilder withEmail(String email) {
            user.setEmail(email);
            return this;
        }

        public UserBuilder withPhone(String phone) {
            user.setPhone(phone);
            return this;
        }

        public UserBuilder withDateOfBirth(String dateOfBirth) {
            user.setDateOfBirth(dateOfBirth);
            return this;
        }

        public UserBuilder withGender(String gender) {
            user.setGender(gender);
            return this;
        }

        public UserBuilder withNationality(String nationality) {
            user.setNationality(nationality);
            return this;
        }

        public UserBuilder withAddress(String address) {
            user.setAddress(address);
            return this;
        }

        public UserBuilder withPincode(String pincode) {
            user.setPincode(pincode);
            return this;
        }

        public UserBuilder withDistrict(String district) {
            user.setDistrict(district);
            return this;
        }

        public UserBuilder withState(String state) {
            user.setState(state);
            return this;
        }

        public UserBuilder withAccountNumber(String accountNumber) {
            user.setAccountNumber(accountNumber);
            return this;
        }

        public UserBuilder withBalance(double balance) {
            user.setBalance(balance);
            return this;
        }

        public UserBuilder withDebitCardNumber(String debitCardNumber) {
            user.setDebitCardNumber(debitCardNumber);
            return this;
        }

        public UserBuilder withCardExpiry(String cardExpiry) {
            user.setCardExpiry(cardExpiry);
            return this;
        }

        public UserBuilder withCvv(String cvv) {
            user.setCvv(cvv);
            return this;
        }

        public User build() {
            return user;
        }
    }
}