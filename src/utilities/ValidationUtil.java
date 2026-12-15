package utilities;

import exceptions.InvalidClaimException;
import exceptions.InvalidItemException;
import models.CampusItem;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Input validation helpers demonstrating 'throw', 'throws', String methods,
 * and checked custom exceptions (Lectures 6-15).
 */
public final class ValidationUtil {

    private ValidationUtil() {
    }

    public static String requireNonBlank(String value, String fieldName) throws InvalidItemException {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidItemException(fieldName + " cannot be empty.");
        }
        return value.trim();
    }

    public static void validateItem(CampusItem item) throws InvalidItemException {
        if (item == null) {
            throw new InvalidItemException("Item record cannot be null.");
        }
        item.setItemName(requireNonBlank(item.getItemName(), "Item name"));
        item.setCategory(requireNonBlank(item.getCategory(), "Category"));
        item.setDescription(requireNonBlank(item.getDescription(), "Description"));
        item.setLocation(requireNonBlank(item.getLocation(), "Location"));

        if (item.getItemName().length() < 2) {
            throw new InvalidItemException("Item name must be at least 2 characters.");
        }
        if (item.getEventDate() == null) {
            throw new InvalidItemException("Event date is required (YYYY-MM-DD).");
        }
        if (item.getEventDate().isAfter(LocalDate.now())) {
            throw new InvalidItemException("Event date cannot be in the future.");
        }
    }

    public static LocalDate parseDateStrict(String dateText) throws InvalidItemException {
        String clean = requireNonBlank(dateText, "Date");
        try {
            LocalDate parsed = LocalDate.parse(clean);
            if (parsed.isAfter(LocalDate.now())) {
                throw new InvalidItemException("Date cannot be in the future: " + clean);
            }
            return parsed;
        } catch (DateTimeParseException ex) {
            throw new InvalidItemException("Invalid date format '" + clean + "'. Expected YYYY-MM-DD.", ex);
        }
    }

    public static void validateEmail(String email) throws IllegalArgumentException {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email address is required.");
        }
        String trimmed = email.trim().toLowerCase();
        if (trimmed.contains(" ")) {
            throw new IllegalArgumentException("Email address cannot contain spaces: " + email);
        }
        int atPos = trimmed.indexOf('@');
        int dotPos = trimmed.lastIndexOf('.');
        if (atPos <= 0 || dotPos <= atPos + 1 || dotPos >= trimmed.length() - 1) {
            throw new IllegalArgumentException("Invalid email format: " + email);
        }
    }

    public static void validatePhone(String phone) throws IllegalArgumentException {
        if (phone == null || phone.trim().isEmpty()) {
            return; // Phone is optional
        }
        String digits = phone.trim().replaceAll("[\\s\\-()]", "");
        if (digits.startsWith("+")) {
            digits = digits.substring(1);
        }
        if (!digits.matches("\\d{7,15}")) {
            throw new IllegalArgumentException("Invalid phone number format (expected 7-15 digits): " + phone);
        }
    }

    public static void validatePlainPassword(String plainPassword) throws IllegalArgumentException {
        if (plainPassword == null || plainPassword.trim().length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 non-space characters long.");
        }
    }

    public static void validateClaimProof(String proofDescription) throws InvalidClaimException {
        if (proofDescription == null || proofDescription.trim().length() < 10) {
            throw new InvalidClaimException(
                    "Proof description must be at least 10 characters so an Admin can verify ownership.");
        }
    }
}
