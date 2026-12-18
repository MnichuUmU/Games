package com.example.demo1;

import android.content.Context;
import android.widget.ImageView;

import java.util.Locale;

public final class DrawableHelper {

    public static String toResName(String name) {
        return name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
    }

    /** Zwraca 0, jeśli pliku nie ma. */
    public static int getId(Context ctx, String name) {
        return ctx.getResources().getIdentifier(toResName(name), "drawable", ctx.getPackageName());
    }

    public static void setInto(ImageView iv, String name) {
        int id = getId(iv.getContext(), name);
        if (id != 0) iv.setImageResource(id);
        else iv.setImageDrawable(null); // albo R.drawable.placeholder
    }
}
