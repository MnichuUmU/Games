package com.example.demo1;

import android.content.Intent;
import android.os.*;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.*;
import androidx.core.view.*;
import java.util.*;
public class BattleActivity extends AppCompatActivity {

    private BattleManager battle;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<nonBaseCharacter, View> unitViews = new HashMap<>();

    private GridLayout partyGrid, enemyGrid;
    private LinearLayout moonBar, buttonBar;
    private TextView tvLog;

    private boolean selectingTarget = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_battle);
        hideSystemBars();

        partyGrid = findViewById(R.id.partyGrid);
        enemyGrid = findViewById(R.id.enemyGrid);
        moonBar   = findViewById(R.id.moonBar);
        buttonBar = findViewById(R.id.buttonBar);
        tvLog     = findViewById(R.id.tvLog);

        -
        int levelId = getIntent().getIntExtra("levelId", 1);
        int encIdx  = getIntent().getIntExtra("encounterIndex", -1);

        LevelData level;
        try {
            level = LevelRepository.load(this, levelId);
        } catch (Exception e) {
            throw new RuntimeException("Nie można wczytać poziomu " + levelId, e);
        }

        // tło
        DrawableHelper.setInto((ImageView) findViewById(R.id.battleBackground), level.background);

        // wybór starcia
        Encounter enc = (encIdx >= 0 && encIdx < level.encounters.size())
                ? level.encounters.get(encIdx)
                : level.encounters.get(new Random().nextInt(level.encounters.size()));

        // wrogowie z danych
        List<nonBaseCharacter> enemies = new ArrayList<>();
        for (EnemySpawn s : enc.enemies) {
            Character base = GameRepository.get().getCharacterById(s.characterId);
            enemies.add(new nonBaseCharacter(base, s.level));
        }

        // drużyna i przedmioty gracza
        List<nonBaseCharacter> party = GameRepository.get().getActiveParty();
        Map<Item, Integer> inv = GameRepository.get().getInventory();

        battle = new BattleManager(party, enemies, inv);

        buildUnits(partyGrid, battle.getParty(), false);
        buildUnits(enemyGrid, battle.getEnemies(), true);
        setupButtons();
        showLog("Walka się zaczyna!");
        refreshUi();
    }

    private void buildUnits(GridLayout grid, List<nonBaseCharacter> units, boolean isEnemy) {
        grid.removeAllViews();
        grid.setRowCount((int) Math.ceil(units.size() / 2.0));

        for (nonBaseCharacter u : units) {
            View v = getLayoutInflater().inflate(R.layout.item_unit, grid, false);

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED, 1f),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f));
            lp.width = 0;
            lp.height = 0;
            v.setLayoutParams(lp);

            ImageView sprite = v.findViewById(R.id.imgSprite);
            DrawableHelper.setInto(sprite, u.CharacterName);
            // wrogowie patrzą w lewo, w stronę drużyny (odbicie poziome)
            if (isEnemy) sprite.setScaleX(-1f);

            ((TextView) v.findViewById(R.id.tvName))
                    .setText(u.CharacterName + " Lv" + u.Level);

            if (isEnemy) v.setOnClickListener(x -> onEnemyTapped(u));

            unitViews.put(u, v);
            grid.addView(v);
        }
    }

    // ---------- przyciski ----------
    private void setupButtons() {
        findViewById(R.id.btnAttack).setOnClickListener(v -> {
            selectingTarget = true;
            showLog("Wybierz wroga...");
            refreshUi();
        });

        findViewById(R.id.btnSkill).setOnClickListener(v ->
                Toast.makeText(this, "Skille wkrótce", Toast.LENGTH_SHORT).show());

        findViewById(R.id.btnPass).setOnClickListener(v -> doAction(battle.pass()));
        findViewById(R.id.btnGuard).setOnClickListener(v -> doAction(battle.guard()));
        findViewById(R.id.btnAuto).setOnClickListener(v -> doAction(battle.auto()));
        findViewById(R.id.btnItem).setOnClickListener(v -> showItemDialog());

        findViewById(R.id.btnFlee).setOnClickListener(v -> {
            battle.flee();
            proceed();
        });
    }

    private void onEnemyTapped(nonBaseCharacter enemy) {
        if (!selectingTarget || !enemy.isAlive()) return;
        selectingTarget = false;
        doAction(battle.attack(enemy));
    }

    private void showItemDialog() {
        List<Item> items = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (Map.Entry<Item, Integer> e : battle.getInventory().entrySet()) {
            if (e.getValue() > 0) {
                items.add(e.getKey());
                labels.add(e.getKey().name + " x" + e.getValue());
            }
        }
        if (items.isEmpty()) {
            Toast.makeText(this, "Brak przedmiotów", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Przedmiot")
                .setItems(labels.toArray(new String[0]), (d, which) -> showTargetDialog(items.get(which)))
                .show();
    }

    private void showTargetDialog(Item item) {
        List<nonBaseCharacter> party = battle.getParty();
        String[] names = new String[party.size()];
        for (int i = 0; i < names.length; i++) {
            nonBaseCharacter c = party.get(i);
            names[i] = c.CharacterName + " (" + Math.round(c.CurrentHP) + "/" + Math.round(c.MaxHP) + ")";
        }
        new AlertDialog.Builder(this)
                .setTitle("Na kogo?")
                .setItems(names, (d, which) -> doAction(battle.useItem(item, party.get(which))))
                .show();
    }

    // ---------- przepływ ----------
    private void doAction(ActionResult r) {
        selectingTarget = false;
        showLog(r.log);
        if (r.target != null && unitViews.containsKey(r.target)) flash(unitViews.get(r.target));
        proceed();
    }

    private void proceed() {
        refreshUi();
        switch (battle.getState()) {
            case ENEMY_TURN:
                handler.postDelayed(this::enemyStep, 800);
                break;
            case VICTORY:
                finishBattle("VICTORY");
                break;
            case DEFEAT:
                finishBattle("DEFEAT");
                break;
            case FLED:
                finishBattle("FLED");
                break;
            default:
                break;
        }
    }

    private void enemyStep() {
        ActionResult r = battle.enemyStep();
        showLog(r.log);
        if (r.target != null && unitViews.containsKey(r.target)) flash(unitViews.get(r.target));
        proceed();
    }

    private void finishBattle(String result) {
        Toast.makeText(this, result, Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK, new Intent().putExtra("result", result));
        handler.postDelayed(this::finish, 1200);
    }

    // ---------- odświeżanie UI ----------
    private void refreshUi() {
        nonBaseCharacter active = battle.getCurrentActor();

        for (Map.Entry<nonBaseCharacter, View> e : unitViews.entrySet()) {
            nonBaseCharacter u = e.getKey();
            View v = e.getValue();

            ProgressBar hp = v.findViewById(R.id.hpBar);
            hp.setProgress(Math.round(1000f * u.CurrentHP / u.MaxHP));

            v.setAlpha(u.isAlive() ? 1f : 0.25f);

            // aktywna postać lekko powiększona
            float scale = (u == active) ? 1.12f : 1f;
            v.setScaleX(scale);
            v.setScaleY(scale);

            // podświetlenie wrogów do wyboru
            boolean isEnemy = battle.getEnemies().contains(u);
            v.setBackgroundColor(isEnemy && selectingTarget && u.isAlive() ? 0x55FF0000 : 0x00000000);
        }

        drawMoons();

        boolean playerTurn = battle.getState() == BattleManager.State.PLAYER_TURN;
        for (int i = 0; i < buttonBar.getChildCount(); i++) buttonBar.getChildAt(i).setEnabled(playerTurn);
    }

    private void drawMoons() {
        moonBar.removeAllViews();
        PressTurnPool p = battle.getPool();
        int full = p.getFullIcons();

        for (int i = 0; i < p.getTotalSlots(); i++) {
            TextView t = new TextView(this);
            t.setTextSize(22);
            if (i < full)                           t.setText("🌕");
            else if (i == full && p.hasHalfIcon())  t.setText("🌗");
            else                                    t.setText("🌑");
            moonBar.addView(t);
        }
    }

    private void showLog(String s) { if (s != null) tvLog.setText(s); }

    private void flash(View v) {
        v.animate().alpha(0.3f).setDuration(80)
                .withEndAction(() -> v.animate().alpha(1f).setDuration(120).start()).start();
    }

    private void hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat c =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        c.hide(WindowInsetsCompat.Type.systemBars());
        c.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}

