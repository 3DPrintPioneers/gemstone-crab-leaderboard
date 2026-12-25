package com.gemstonecrableaderboard;

// All clocks use game ticks. A round is counted only on a confirmed burrow.
final class Training {
    static final int UNKNOWN = -1;
    int attack, strength, defence;
    int tick, rounds, gems, damage, attackers, xp, roundXp;
    int start = UNKNOWN, firstAttack = UNKNOWN, lastAttack = UNKNOWN, end = UNKNOWN;
    int valid = UNKNOWN, sample = UNKNOWN, deadline = UNKNOWN, lastSeen = UNKNOWN;
    boolean warned, idleWarned, eligible, attacking;
    int mined;

    void observe(int ratio, int scale, boolean targeting) {
        lastSeen = tick;
        attacking = targeting;
        if (targeting) engage();
        if (scale <= 0 || ratio < 0 || ratio > scale) return;
        // The bar spans 1,000 ticks. Interpolate between changes instead of
        // pushing the deadline back every time the same segment is reported.
        valid = tick;
        int left = (int) Math.round(1000.0 * ratio / scale);
        if (sample == UNKNOWN || left < sample) {
            sample = left;
            deadline = tick + left;
        }
    }

    void engage() {
        if (start == UNKNOWN) start = tick;
        if (firstAttack == UNKNOWN) firstAttack = tick;
        lastAttack = tick;
        idleWarned = false;
    }

    // One estimate per tick across all non-HP combat skills, even on shared styles.
    int recordXp(int combatXp, int hpXp) {
        xp += combatXp + hpXp;
        roundXp += combatXp + hpXp;
        if (combatXp <= 0) return 0;
        int estimate = Math.max(1, Math.round(combatXp / 3.5f));
        damage += estimate;
        return estimate;
    }

    int seconds() {
        if (deadline == UNKNOWN || end != UNKNOWN || tick - valid > 5) return UNKNOWN;
        int left = deadline - tick;
        return left < -10 ? UNKNOWN : (Math.max(0, left) * 3 + 4) / 5;
    }

    boolean warn(int lead) {
        int seconds = seconds();
        if (firstAttack == UNKNOWN || warned || lead <= 0 || seconds < 0 || seconds > lead)
            return false;
        warned = true;
        return true;
    }

    boolean idle(int delay) {
        if (delay <= 0
                || attacking
                || lastAttack == UNKNOWN
                || idleWarned
                || end != UNKNOWN
                || (tick - lastAttack) * 3 < delay * 5) return false;
        idleWarned = true;
        return true;
    }

    boolean burrow() {
        if (end != UNKNOWN) return false;
        end = tick;
        attacking = false;
        if (firstAttack == UNKNOWN) return false;
        rounds++;
        return true;
    }

    void gem() {
        if (end != UNKNOWN && mined < 3) {
            mined++;
            gems++;
        }
    }

    void nextRound() {
        firstAttack = lastAttack = end = valid = sample = deadline = lastSeen = UNKNOWN;
        warned = idleWarned = eligible = attacking = false;
        damage = attackers = roundXp = mined = 0;
    }

    double dps() {
        int until = end == UNKNOWN ? tick : end;
        return damage / (0.6 * Math.max(1, until - firstAttack));
    }

    long hourly() {
        return 6000L * xp / Math.max(1, tick - start);
    }
}
