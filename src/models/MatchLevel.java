package models;
public enum MatchLevel {
    HIGH,
    POSSIBLE,
    LOW;

    public static MatchLevel fromScore(double score) {
        if (score >= 80.0) {
            return HIGH;
        }
        if (score >= 50.0) {
            return POSSIBLE;
        }
        return LOW;
    }
}
