package generics;

import models.CampusItem;

import java.util.List;

/**
 * Generic repository contract bounded to CampusItem subtypes (Lectures 47-48).
 */
public interface Repository<T extends CampusItem> {

    void save(T item);

    T findById(int id);

    List<T> findAll();

    boolean deleteById(int id);
}
