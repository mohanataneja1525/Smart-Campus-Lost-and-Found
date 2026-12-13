package demos;

/**
 * Lectures 6-9 Demo: String Immutability, String Constant Pool (== vs .equals vs intern),
 * and StringBuilder vs StringBuffer behavior for viva explanation.
 */
public class StringPoolAndImmutabilityDemo {

    public static void main(String[] args) {
        System.out.println("=== String Immutability & String Pool Demo ===");

        // 1. String Immutability: operations return a new String; original stays unchanged
        String original = "Wallet";
        String modified = original.concat(" - Black").toUpperCase();
        System.out.println("Original string (unchanged): " + original);
        System.out.println("New string returned        : " + modified);

        // 2. String Pool: identical string literals share the same pooled reference
        String pooled1 = "Electronics";
        String pooled2 = "Electronics";
        // 'new String(...)' allocates a distinct object on the heap outside the pool
        String heapString = new String("Electronics");
        String internedHeap = heapString.intern();

        System.out.println("pooled1 == pooled2 (same pool ref)     : " + (pooled1 == pooled2));
        System.out.println("pooled1 == heapString (diff ref)       : " + (pooled1 == heapString));
        System.out.println("pooled1.equals(heapString) (value eq)  : " + pooled1.equals(heapString));
        System.out.println("pooled1 == heapString.intern() (pooled): " + (pooled1 == internedHeap));

        // 3. StringBuilder (non-synchronized, fast) vs StringBuffer (synchronized, thread-safe)
        StringBuilder sb = new StringBuilder("Lost");
        sb.append(" Item");
        StringBuffer sbuf = new StringBuffer("Found");
        sbuf.append(" Item");
        System.out.println("StringBuilder result: " + sb);
        System.out.println("StringBuffer result : " + sbuf);
    }

    public static boolean verifyDemoAssertions() {
        String original = "Wallet";
        String modified = original.toUpperCase();
        String p1 = "Electronics";
        String p2 = "Electronics";
        String heap = new String("Electronics");
        return "Wallet".equals(original)
                && "WALLET".equals(modified)
                && (p1 == p2)
                && (p1 != heap)
                && p1.equals(heap)
                && (p1 == heap.intern());
    }
}
