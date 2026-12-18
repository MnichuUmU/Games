package com.example.demo1;

public class ActionResult {
    public Outcome outcome = Outcome.NONE;
    public nonBaseCharacter actor, target;
    public float damage;      // obrażenia zadane (lub odbite)
    public float healed;      // przy ABSORB / itemach
    public int halvesSpent;
    public String log;
}
