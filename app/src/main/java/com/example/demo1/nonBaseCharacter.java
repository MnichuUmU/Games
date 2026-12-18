package com.example.demo1;

public class nonBaseCharacter extends Character {
    public static final float LEVEL_GROWTH = 1.05f;

    public int Level;
    public float MaxHP;
    public float CurrentHP, CurrentDMG, CurrentDefense, CurrentLUCK, CurrentAglity;

    // runtime w walce
    public boolean guarding = false;

    public nonBaseCharacter(Character base, int level) {
        super(base);
        setLevel(level, true);
    }

    public void setLevel(int level, boolean fullHeal) {
        this.Level = Math.max(1, level);
        float mult = (float) Math.pow(LEVEL_GROWTH, Level - 1);
        MaxHP = BaseHP * mult;
        CurrentDMG = BaseDMG * mult;
        CurrentDefense = BaseDefense * mult;
        CurrentLUCK = BaseLUCK * mult;
        CurrentAglity = BaseAglity * mult;
        if (fullHeal) CurrentHP = MaxHP;
        else CurrentHP = Math.min(CurrentHP, MaxHP);
    }

    public boolean isAlive() { return CurrentHP > 0; }

    public void heal(float amount) {
        CurrentHP = Math.min(MaxHP, CurrentHP + amount);
    }
}
