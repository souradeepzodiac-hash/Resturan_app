package com.restaurant.utils;

import java.math.BigDecimal;
import java.util.regex.Pattern;

public final class Validators {
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^[+]?[-0-9() ]{7,20}$");
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._-]{3,32}$");

    private Validators() {
    }

    public static void requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(field + " is required.");
        }
    }

    public static void requirePositive(BigDecimal value, String field) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException(field + " cannot be negative.");
        }
    }

    public static void requirePositive(double value, String field) {
        if (value < 0) {
            throw new ValidationException(field + " cannot be negative.");
        }
    }

    public static void requireQuantity(int qty, String field) {
        if (qty < 0) {
            throw new ValidationException(field + " cannot be negative.");
        }
    }

    public static void requireQuantityPositive(int qty, String field) {
        if (qty <= 0) {
            throw new ValidationException(field + " must be greater than zero.");
        }
    }

    public static void requireEmail(String email, boolean required) {
        if (email == null || email.isBlank()) {
            if (required) {
                throw new ValidationException("Email is required.");
            }
            return;
        }
        if (!EMAIL.matcher(email.trim()).matches()) {
            throw new ValidationException("Enter a valid email address.");
        }
    }

    public static void requirePhone(String phone, boolean required) {
        if (phone == null || phone.isBlank()) {
            if (required) {
                throw new ValidationException("Phone number is required.");
            }
            return;
        }
        if (!PHONE.matcher(phone.trim()).matches()) {
            throw new ValidationException("Enter a valid phone number.");
        }
    }

    public static void requireUsername(String username) {
        requireText(username, "Username");
        if (!USERNAME.matcher(username.trim()).matches()) {
            throw new ValidationException("Username must be 3-32 letters, numbers, dots, underscores or hyphens.");
        }
    }

    public static void requirePassword(String password) {
        if (password == null || password.length() < 8) {
            throw new ValidationException("Password must be at least 8 characters.");
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new ValidationException("Password must contain at least one letter and one number.");
        }
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    public static boolean isValidPhone(String phone) {
        return phone != null && PHONE.matcher(phone.trim()).matches();
    }
}
