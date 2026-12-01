package com.example.demo1;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.demo1.game.MapView;

public class MapActivity extends AppCompatActivity {
    int lvlId;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_game);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                //nic ma nie robić ma być puste
            }
        });

        boolean isContinue = getIntent().getBooleanExtra("continue", false);
        // later: if (isContinue) load saved data, else start fresh


        MapView mapView = findViewById(R.id.mapView);
        mapView.setOnLevelClickListener(level -> {
            Toast.makeText(this, "Level: " + level, Toast.LENGTH_SHORT).show();
            //Intent intent = new Intent(this, LevelActivity.class);
            //intent.putExtra("level", level);
            //startActivity(intent);
        });

        //UI
        ImageView exit = findViewById(R.id.btn_exit);
        exit.setOnClickListener(v -> finish()); // goes back to last screen(main manu)

        ImageView village = findViewById(R.id.btn_vilage);
        village.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                //save()
                //temp goes to MainActivity
                Intent intent = new Intent(getApplicationContext(), MainActivity.class);
                startActivity(intent);
            }
        });

    }
}