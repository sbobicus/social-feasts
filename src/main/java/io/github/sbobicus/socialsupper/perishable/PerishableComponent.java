package io.github.sbobicus.socialsupper.perishable;

public class PerishableComponent {

    private int freshness;                   // 0–10
    private long nextRotEventAt;             // event time in ms
    private long minRotWait;
    private double lambdaBase;
    private double alpha;
    private double beta;

    public PerishableComponent(double lambdaBase, double alpha, double beta, 
                               long minRotWait, int localFreshness, long now) {
        this.lambdaBase = lambdaBase;
        this.alpha = alpha;
        this.beta = beta;
        this.minRotWait = minRotWait;
        this.freshness = 10;                 // new batches start perfect
        this.nextRotEventAt = now;
        scheduleNextRotEvent(freshness);
    }

    public int getFreshness() { 
        return freshness; 
    }

    public long getNextRotEvent() {
        return nextRotEventAt;
    }

    public void decreaseFreshness() {
        if (0 == freshness) return;
        freshness = freshness - 1;
    }

    public void scheduleNextRotEvent(int containerFreshness) {
        if (0 == freshness) {
            nextRotEventAt = Long.MAX_VALUE;
            return;
        }
        double rottenness = (10.0 - freshness) / 10.0; 
        double containerRottenness = (10.0 - containerFreshness) / 10.0;
        double lambda = lambdaBase * (1.0 + alpha * rottenness) * (1.0 + beta * containerRottenness);

        double U = Math.random();
        long T_milliseconds = (long)(3600000.0 * -Math.log(U) / lambda);
        nextRotEventAt += Math.max(T_milliseconds, minRotWait * 1L<<freshness);
    }
}
