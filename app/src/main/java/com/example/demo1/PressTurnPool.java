package com.example.demo1;

public class PressTurnPool {
    private int halves;
    private int totalSlots;

    public PressTurnPool(int members) {
        halves = members * 2;
        totalSlots = members;
    }

    public boolean isEmpty()     { return halves <= 0; }
    public int getFullIcons()    { return halves / 2; }
    public boolean hasHalfIcon() { return halves % 2 == 1; }
    public int getHalves()       { return halves; }
    public int getTotalSlots()   { return Math.max(totalSlots, (halves + 1) / 2); }

    /** Jeśli zostaje tylko połówka, koszt pełny zużywa tylko ją (clamp do 0). */
    public int spend(int cost) {
        int spent = Math.min(cost, halves);
        halves -= spent;
        return spent;
    }

    public void endTurn() { halves = 0; }

    /** Do specjalnych ataków dodających tury. */
    public void add(int halvesToAdd) { halves += halvesToAdd; }
}
