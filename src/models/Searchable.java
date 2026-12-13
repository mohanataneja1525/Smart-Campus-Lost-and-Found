package models;

/**
 * Interface for entities that support keyword-based searching.
 */
public interface Searchable {
    boolean matchesKeyword(String keyword);
}
