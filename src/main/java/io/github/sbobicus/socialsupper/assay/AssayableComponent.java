package io.github.sbobicus.socialsupper.assay;

public class AssayableComponent {

    public enum Comparison {
        LEFT_GREATER,
        RIGHT_GREATER,
        APPROX_EQUAL
    }

    private int flavor;                       // 0–100
    private int satiation;                    // 0–100
    private int complexity;                   // 0–100

    public AssayableComponent(int flavor, int satiation, int complexity) {
        this.flavor = flavor;
        this.satiation = satiation;
        this.complexity = complexity;
    }

    public int getFlavor() {
        return flavor;
    }

    public int getSatiation() {
        return satiation;
    }

    public int getComplexity() {
        return complexity;
    }

    public Comparison compareFlavor(AssayableComponent ac, int tolerance) {
        return compare(this.flavor, ac.flavor, tolerance);
    }

    public Comparison compareSatiation(AssayableComponent ac, int tolerance) {
        return compare(this.satiation, ac.satiation, tolerance);
    }

    public Comparison compareComplexity(AssayableComponent ac, int tolerance) {
        return compare(this.complexity, ac.complexity, tolerance);
    }

    private Comparison compare(int left, int right, int tolerance) {
        int diff = left - right;
        if (Math.abs(diff) <= tolerance) {
            return Comparison.APPROX_EQUAL;
        }
        return diff > 0 ? Comparison.LEFT_GREATER : Comparison.RIGHT_GREATER;
    }
}
