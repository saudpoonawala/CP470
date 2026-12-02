package com.example.androidassignments;

import android.os.Bundle;
import android.util.Log;
import android.content.Intent;
import android.widget.Button;
import android.widget.Toast;
import android.widget.Spinner;
import android.widget.ArrayAdapter;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.i(TAG, "inside onCreate");

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {
                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());
                    v.setPadding(systemBars.left, systemBars.top,
                            systemBars.right, systemBars.bottom);
                    return insets;
                });

        Button button = findViewById(R.id.button);
        button.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this, ListItemsActivity.class);
            startActivityForResult(intent, 10);
        });

        Button startChatButton = findViewById(R.id.startChatButton);
        startChatButton.setOnClickListener(v -> {
            Log.i(TAG, "User clicked Start Chat");
            Intent intent = new Intent(
                    MainActivity.this, ChatWindow.class);
            startActivity(intent);
        });

        Button testToolbarButton =
                findViewById(R.id.testToolbarButton);

        testToolbarButton.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this, TestToolbar.class);
            startActivity(intent);
        });

        // Assignment 3 Part 2: Canadian city selection
        Spinner citySpinner = findViewById(R.id.citySpinner);

        ArrayList<String> cities = new ArrayList<>();

        // Load Canadian locations from the OpenWeatherMap dataset
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        getAssets().open("canadian_cities.txt"),
                        "UTF-8"))) {

            String line;

            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    cities.add(line.trim());
                }
            }

        } catch (IOException e) {
            Log.e(TAG, "Unable to load Canadian cities", e);
        }

        // Fallback if the city file cannot be loaded
        if (cities.isEmpty()) {
            cities.add("Ottawa");
        }

        Log.i(TAG, "Canadian cities loaded: " + cities.size());

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                cities
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        citySpinner.setAdapter(adapter);

        // Select Ottawa by default
        int ottawaIndex = cities.indexOf("Ottawa");

        if (ottawaIndex >= 0) {
            citySpinner.setSelection(ottawaIndex);
        }

        // Launch WeatherForecast with the selected city
        Button weatherForecastButton =
                findViewById(R.id.weatherForecastButton);

        weatherForecastButton.setOnClickListener(v -> {
            String city = citySpinner.getSelectedItem().toString();

            Log.i(TAG, "Selected weather city: " + city);

            Intent intent = new Intent(
                    MainActivity.this, WeatherForecast.class);

            intent.putExtra("city", city);
            startActivity(intent);
        });
    }

    @Override
    protected void onActivityResult(
            int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 10
                && resultCode == RESULT_OK
                && data != null) {

            String messagePassed =
                    data.getStringExtra("Response");

            if (messagePassed != null) {
                Toast.makeText(
                        MainActivity.this,
                        getString(
                                R.string.activity_result_message,
                                messagePassed),
                        Toast.LENGTH_LONG
                ).show();

                Log.i(TAG, "Received response: " + messagePassed);
            }
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.i(TAG, "inside onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.i(TAG, "inside onResume");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.i(TAG, "inside onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.i(TAG, "inside onStop");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.i(TAG, "inside onDestroy");
    }
}