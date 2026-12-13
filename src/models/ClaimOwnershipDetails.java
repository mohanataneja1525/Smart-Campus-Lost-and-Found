package models;

/**
 * Structured ownership verification questionnaire answers submitted by a student
 * when claiming a FoundItem. Serializes cleanly into claims.proof_description
 * so existing database schema and constraints remain backward-compatible.
 */
public class ClaimOwnershipDetails {

    private String itemColor;
    private String brand;
    private String distinctiveFeatures;
    private String contentsInside;
    private String lostDateAndPlace;
    private String additionalProof;

    public ClaimOwnershipDetails() {
    }

    public ClaimOwnershipDetails(String itemColor, String brand, String distinctiveFeatures,
                                 String contentsInside, String lostDateAndPlace, String additionalProof) {
        this.itemColor = clean(itemColor);
        this.brand = clean(brand);
        this.distinctiveFeatures = clean(distinctiveFeatures);
        this.contentsInside = clean(contentsInside);
        this.lostDateAndPlace = clean(lostDateAndPlace);
        this.additionalProof = clean(additionalProof);
    }

    public String toFormattedProofText() {
        StringBuilder sb = new StringBuilder();
        sb.append("Colour: ").append(orNa(itemColor)).append("\n");
        sb.append("Brand: ").append(orNa(brand)).append("\n");
        sb.append("Distinctive Features: ").append(orNa(distinctiveFeatures)).append("\n");
        sb.append("Contents Inside: ").append(orNa(contentsInside)).append("\n");
        sb.append("Lost Date & Place: ").append(orNa(lostDateAndPlace)).append("\n");
        sb.append("Additional Proof: ").append(orNa(additionalProof));
        return sb.toString();
    }

    private String clean(String value) {
        return value != null ? value.trim() : "";
    }

    private String orNa(String value) {
        return (value == null || value.trim().isEmpty()) ? "N/A" : value.trim();
    }

    public String getItemColor() {
        return itemColor;
    }

    public void setItemColor(String itemColor) {
        this.itemColor = clean(itemColor);
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = clean(brand);
    }

    public String getDistinctiveFeatures() {
        return distinctiveFeatures;
    }

    public void setDistinctiveFeatures(String distinctiveFeatures) {
        this.distinctiveFeatures = clean(distinctiveFeatures);
    }

    public String getContentsInside() {
        return contentsInside;
    }

    public void setContentsInside(String contentsInside) {
        this.contentsInside = clean(contentsInside);
    }

    public String getLostDateAndPlace() {
        return lostDateAndPlace;
    }

    public void setLostDateAndPlace(String lostDateAndPlace) {
        this.lostDateAndPlace = clean(lostDateAndPlace);
    }

    public String getAdditionalProof() {
        return additionalProof;
    }

    public void setAdditionalProof(String additionalProof) {
        this.additionalProof = clean(additionalProof);
    }
}
