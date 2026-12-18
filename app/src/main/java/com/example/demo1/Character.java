package com.example.demo1;

import java.util.ArrayList;
import java.util.List;

public class Character {
    public int CharacterID;
    public String CharacterName;
    public Rarity summonTier;
    public String CharacterDescription;
    public Element Fire, Ice, Wind, Telekinetic, Soul, Dark;
    public float BaseHP, BaseDMG, BaseDefense, BaseLUCK, BaseAglity;
    public List<Skills> ListofSkills = new ArrayList<>();

    public Character() {}

    // konstruktor kopiujący (używany przez nonBaseCharacter)
    protected Character(Character o) {
        CharacterID = o.CharacterID;
        CharacterName = o.CharacterName;
        summonTier = o.summonTier;
        CharacterDescription = o.CharacterDescription;
        Fire = o.Fire; Ice = o.Ice; Wind = o.Wind;
        Telekinetic = o.Telekinetic; Soul = o.Soul; Dark = o.Dark;
        BaseHP = o.BaseHP; BaseDMG = o.BaseDMG; BaseDefense = o.BaseDefense;
        BaseLUCK = o.BaseLUCK; BaseAglity = o.BaseAglity;
        ListofSkills = o.ListofSkills;
    }

    public Element getAffinity(ElementType type) {
        switch (type) {
            case FIRE:        return Fire;
            case ICE:         return Ice;
            case WIND:        return Wind;
            case TELEKINETIC: return Telekinetic;
            case SOUL:        return Soul;
            case DARK:        return Dark;
            default:          return Element.Neutral; // PHYSICAL
        }
    }
}

