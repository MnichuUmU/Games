package com.example.demo1;
import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
public final class LevelRepository {

    public static LevelData load(Context ctx, int levelId) throws IOException, JSONException {
        JSONArray levels = new JSONObject(readAsset(ctx, "levels.json")).getJSONArray("levels");
        for (int i = 0; i < levels.length(); i++) {
            JSONObject o = levels.getJSONObject(i);
            if (o.getInt("levelId") != levelId) continue;

            LevelData d = new LevelData();
            d.levelId = levelId;
            d.name = o.optString("name");
            d.background = o.optString("background");

            JSONArray encs = o.getJSONArray("encounters");
            for (int e = 0; e < encs.length(); e++) {
                Encounter enc = new Encounter();
                JSONArray arr = encs.getJSONObject(e).getJSONArray("enemies");
                for (int k = 0; k < arr.length(); k++) {
                    EnemySpawn s = new EnemySpawn();
                    s.characterId = arr.getJSONObject(k).getInt("characterId");
                    s.level = arr.getJSONObject(k).getInt("level");
                    enc.enemies.add(s);
                }
                d.encounters.add(enc);
            }
            return d;
        }
        throw new IllegalArgumentException("Brak poziomu " + levelId);
    }

    private static String readAsset(Context ctx, String name) throws IOException {
        try (InputStream is = ctx.getAssets().open(name);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toString("UTF-8");
        }
    }
}

