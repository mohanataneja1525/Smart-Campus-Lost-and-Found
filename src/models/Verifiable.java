package models;

/**
 * Interface for entities requiring formal Admin verification (such as ownership claims).
 */
public interface Verifiable {
    boolean isVerified();
    void markVerified(int adminUserId, String notes);
}
