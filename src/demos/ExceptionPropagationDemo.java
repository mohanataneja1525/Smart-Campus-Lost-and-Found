package demos;

import exceptions.InvalidItemException;

/**
 * Lectures 10-15 Demo: Checked vs Unchecked Exceptions and Multi-Method Exception Propagation.
 * Shows how a checked exception requires explicit 'throws' declarations up the call stack,
 * while an unchecked RuntimeException propagates automatically until caught.
 */
public class ExceptionPropagationDemo {

    public static void main(String[] args) {
        System.out.println("=== Checked vs Unchecked Exception Propagation Demo ===");

        // 1. Checked Exception propagation (requires 'throws')
        try {
            layerOneChecked("");
        } catch (InvalidItemException e) {
            System.out.println("Caught checked exception propagated from layerThree: " + e.getMessage());
        }

        // 2. Unchecked RuntimeException propagation (does not require 'throws')
        try {
            layerOneUnchecked(-5);
        } catch (IllegalArgumentException e) {
            System.out.println("Caught unchecked RuntimeException propagated from layerThree: " + e.getMessage());
        }
    }

    public static void layerOneChecked(String category) throws InvalidItemException {
        layerTwoChecked(category);
    }

    private static void layerTwoChecked(String category) throws InvalidItemException {
        layerThreeChecked(category);
    }

    private static void layerThreeChecked(String category) throws InvalidItemException {
        if (category == null || category.trim().isEmpty()) {
            throw new InvalidItemException("Checked propagation: category cannot be blank.");
        }
    }

    public static void layerOneUnchecked(int itemId) {
        layerTwoUnchecked(itemId);
    }

    private static void layerTwoUnchecked(int itemId) {
        layerThreeUnchecked(itemId);
    }

    private static void layerThreeUnchecked(int itemId) {
        if (itemId <= 0) {
            throw new IllegalArgumentException("Unchecked propagation: itemId must be positive.");
        }
    }
}
