package com.example.demo1;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class BattleManager  {
    public enum State { PLAYER_TURN, ENEMY_TURN, VICTORY, DEFEAT, FLED }

    // koszty w połówkach
    public static final int COST_NORMAL = 2;
    public static final int COST_WEAK   = 1;
    public static final int COST_PASS   = 1;
    public static final int COST_MISS   = 4;
    public static final int COST_GUARD  = 2;
    public static final int COST_ITEM   = 2;

    public static final int MAX_PARTY = 4;
    public static final int MAX_ENEMIES = 6;

    private final List<nonBaseCharacter> party;
    private final List<nonBaseCharacter> enemies;
    private final Map<Item, Integer> inventory;
    private final Random rng = new Random();

    private PressTurnPool pool;
    private State state;
    private int actorIndex = 0;      // kto teraz działa
    private int enemyActorIndex = 0;

    public LevelActivity(List<nonBaseCharacter> party,
                         List<nonBaseCharacter> enemies,
                         Map<Item, Integer> inventory) {
        this.party = party.subList(0, Math.min(MAX_PARTY, party.size()));
        this.enemies = enemies.subList(0, Math.min(MAX_ENEMIES, enemies.size()));
        this.inventory = inventory;
        startPlayerTurn();
    }

    // ---------- gettery dla UI ----------
    public State getState() { return state; }
    public PressTurnPool getPool() { return pool; }
    public List<nonBaseCharacter> getParty() { return party; }
    public List<nonBaseCharacter> getEnemies() { return enemies; }
    public Map<Item, Integer> getInventory() { return inventory; }

    public nonBaseCharacter getCurrentActor() {
        return state == State.PLAYER_TURN ? party.get(actorIndex) : null;
    }

    // ---------- przepływ tur ----------
    private void startPlayerTurn() {
        state = State.PLAYER_TURN;
        pool = new PressTurnPool(alive(party).size());
        for (nonBaseCharacter c : party) c.guarding = false;
        actorIndex = -1;
        advanceActor(party, true);
    }

    private void startEnemyTurn() {
        state = State.ENEMY_TURN;
        pool = new PressTurnPool(alive(enemies).size());
        for (nonBaseCharacter c : enemies) c.guarding = false;
        enemyActorIndex = -1;
    }


    private void advanceActor(List<nonBaseCharacter> side, boolean isPlayer) {
        int idx = isPlayer ? actorIndex : enemyActorIndex;
        for (int i = 0; i < side.size(); i++) {
            idx = (idx + 1) % side.size();
            if (side.get(idx).isAlive()) break;
        }
        if (isPlayer) actorIndex = idx; else enemyActorIndex = idx;
    }

    /** Wywoływane po każdej akcji: sprawdza koniec walki i przełącza tury. */
    private void afterAction() {
        if (alive(enemies).isEmpty()) { state = State.VICTORY; return; }
        if (alive(party).isEmpty())   { state = State.DEFEAT;  return; }

        if (pool.isEmpty()) {
            if (state == State.PLAYER_TURN) startEnemyTurn();
            else startPlayerTurn();
        } else {
            advanceActor(state == State.PLAYER_TURN ? party : enemies,
                    state == State.PLAYER_TURN);
        }
    }

    // ---------- akcje gracza ----------
    public ActionResult attack(nonBaseCharacter target) {
        return attack(target, ElementType.PHYSICAL, 1.0f);
    }

    /** Pod przyszłe skille: element + mnożnik mocy. */
    public ActionResult attack(nonBaseCharacter target, ElementType element, float power) {
        requireState(State.PLAYER_TURN);
        ActionResult r = resolveAttack(party.get(actorIndex), target, element, power);
        afterAction();
        return r;
    }

    public ActionResult pass() {
        requireState(State.PLAYER_TURN);
        nonBaseCharacter a = party.get(actorIndex);
        ActionResult r = simple(a, COST_PASS, a.CharacterName + " pomija turę.");
        afterAction();
        return r;
    }

    public ActionResult guard() {
        requireState(State.PLAYER_TURN);
        nonBaseCharacter a = party.get(actorIndex);
        a.guarding = true;
        ActionResult r = simple(a, COST_GUARD, a.CharacterName + " przyjmuje postawę obronną.");
        afterAction();
        return r;
    }

    public ActionResult useItem(Item item, nonBaseCharacter target) {
        requireState(State.PLAYER_TURN);
        Integer qty = inventory.get(item);
        if (qty == null || qty <= 0) throw new IllegalStateException("Brak przedmiotu");
        inventory.put(item, qty - 1);
        nonBaseCharacter a = party.get(actorIndex);
        float before = target.CurrentHP;
        target.heal(item.healAmount);
        ActionResult r = simple(a, COST_ITEM,
                a.CharacterName + " używa " + item.name + " na " + target.CharacterName + ".");
        r.target = target;
        r.healed = target.CurrentHP - before;
        afterAction();
        return r;
    }

    public void flee() {
        requireState(State.PLAYER_TURN);
        state = State.FLED;
    }

    /** Auto: każdy bije losowego żywego wroga (można rozbudować o szukanie słabości). */
    public ActionResult auto() {
        requireState(State.PLAYER_TURN);
        nonBaseCharacter target = pickBestTarget(party.get(actorIndex), alive(enemies));
        return attack(target);
    }

    // ---------- tura wrogów (wołaj krok po kroku z Handlera) ----------
    public ActionResult enemyStep() {
        requireState(State.ENEMY_TURN);
        advanceActor(enemies, false);
        nonBaseCharacter enemy = enemies.get(enemyActorIndex);
        List<nonBaseCharacter> targets = alive(party);
        nonBaseCharacter target = targets.get(rng.nextInt(targets.size()));
        ActionResult r = resolveAttack(enemy, target, ElementType.PHYSICAL, 1.0f);
        // po akcji wroga: sprawdź koniec / zmianę tury (bez przesuwania aktora gracza)
        if (alive(party).isEmpty()) state = State.DEFEAT;
        else if (pool.isEmpty()) startPlayerTurn();
        return r;
    }

    // ---------- rdzeń: rozstrzyganie ataku ----------
    private ActionResult resolveAttack(nonBaseCharacter atk, nonBaseCharacter def,
                                       ElementType element, float power) {
        ActionResult r = new ActionResult();
        r.actor = atk; r.target = def;

        // 1. Trafienie
        float hitChance = clamp(90f + (atk.CurrentAglity - def.CurrentAglity) * 0.5f, 5f, 95f);
        if (rng.nextFloat() * 100f >= hitChance) {
            r.outcome = Outcome.MISS;
            r.halvesSpent = pool.spend(COST_MISS);
            r.log = atk.CharacterName + " pudłuje!";
            return r;
        }

        // 2. Żywioł obrońcy
        Element aff = def.getAffinity(element);
        boolean crit = rng.nextFloat() * 100f < clamp(atk.CurrentLUCK * 0.5f, 0f, 50f);
        float dmg = baseDamage(atk, def, power);
        if (crit) dmg *= 1.5f;

        switch (aff) {
            case Nullify:
                r.outcome = Outcome.NULL;
                pool.endTurn();
                r.log = def.CharacterName + " blokuje atak!";
                return r;

            case Absorb:
                r.outcome = Outcome.ABSORB;
                float before = def.CurrentHP;
                def.heal(dmg);
                r.healed = def.CurrentHP - before;
                pool.endTurn();
                r.log = def.CharacterName + " pochłania atak!";
                return r;

            case Repel:
                r.outcome = Outcome.REPEL;
                nonBaseCharacter reflectTarget = atk;
                float reflected = baseDamage(def, atk, power); // liczone jak atak odbijającego
                applyDamage(reflectTarget, reflected);
                r.damage = reflected;
                r.target = reflectTarget;
                pool.endTurn();
                r.log = def.CharacterName + " odbija atak!";
                return r;

            case Weak:
                dmg *= 1.5f;
                break;
            case Resist:
                dmg *= 0.5f;
                break;
            default: break; // Neutral
        }

        applyDamage(def, dmg);
        r.damage = dmg;

        boolean weakHit = (aff == Element.Weak);
        if (weakHit || crit) {
            r.outcome = weakHit ? Outcome.WEAK : Outcome.CRIT; // crit = to samo co weak
            r.halvesSpent = pool.spend(COST_WEAK);
        } else {
            r.outcome = Outcome.NORMAL;
            r.halvesSpent = pool.spend(COST_NORMAL);
        }
        r.log = atk.CharacterName + " zadaje " + Math.round(dmg) + " obrażeń " + def.CharacterName
                + (r.outcome == Outcome.WEAK ? " (SŁABOŚĆ!)" : r.outcome == Outcome.CRIT ? " (KRYT!)" : "");
        return r;
    }

    private float baseDamage(nonBaseCharacter atk, nonBaseCharacter def, float power) {
        float d = atk.CurrentDMG * power * (100f / (100f + def.CurrentDefense));
        if (def.guarding) d *= 0.5f;
        d *= 0.9f + rng.nextFloat() * 0.2f; // ±10% losowości
        return Math.max(1f, d);
    }

    private void applyDamage(nonBaseCharacter c, float dmg) {
        c.CurrentHP = Math.max(0f, c.CurrentHP - dmg);
    }

    // ---------- helpery ----------
    private ActionResult simple(nonBaseCharacter a, int cost, String log) {
        ActionResult r = new ActionResult();
        r.actor = a;
        r.halvesSpent = pool.spend(cost);
        r.log = log;
        return r;
    }

    private nonBaseCharacter pickBestTarget(nonBaseCharacter atk, List<nonBaseCharacter> targets) {
        for (nonBaseCharacter t : targets)
            if (t.getAffinity(ElementType.PHYSICAL) == Element.Weak) return t;
        return targets.get(rng.nextInt(targets.size()));
    }

    private List<nonBaseCharacter> alive(List<nonBaseCharacter> side) {
        List<nonBaseCharacter> out = new ArrayList<>();
        for (nonBaseCharacter c : side) if (c.isAlive()) out.add(c);
        return out;
    }

    private void requireState(State s) {
        if (state != s) throw new IllegalStateException("Zły stan walki: " + state);
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
