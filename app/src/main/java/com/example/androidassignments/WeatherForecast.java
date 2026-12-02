package com.example.androidassignments;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.util.Xml;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.xmlpull.v1.XmlPullParser;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class WeatherForecast extends AppCompatActivity {

    private static final String ACTIVITY_NAME = "WeatherForecast";

    private static final String API_KEY =
            "79cecf493cb6e52d25bb7b7050ff723c";

    private TextView cityName;
    private TextView currentTemperature;
    private TextView minTemperature;
    private TextView maxTemperature;

    private ImageView weatherImage;
    private ProgressBar progressBar;

    private ForecastQuery forecastQuery;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_weather_forecast);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {
                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());

                    v.setPadding(
                            systemBars.left + 24,
                            systemBars.top + 24,
                            systemBars.right + 24,
                            systemBars.bottom + 24
                    );

                    return insets;
                });

        cityName = findViewById(R.id.cityName);
        currentTemperature = findViewById(R.id.currentTemperature);
        minTemperature = findViewById(R.id.minTemperature);
        maxTemperature = findViewById(R.id.maxTemperature);
        weatherImage = findViewById(R.id.weatherImage);
        progressBar = findViewById(R.id.weatherProgressBar);

        String city = getIntent().getStringExtra("city");

        if (city == null || city.isEmpty()) {
            city = "Ottawa";
        }

        cityName.setText(city);

        progressBar.setProgress(0);
        progressBar.setVisibility(View.VISIBLE);

        Log.i(ACTIVITY_NAME, "Calling onCreate");
        Log.i(ACTIVITY_NAME, "Selected city: " + city);

        forecastQuery = new ForecastQuery();
        forecastQuery.execute(city);
    }

    // Check whether the weather image exists locally.
    public boolean fileExistance(String fname) {
        File file = getBaseContext().getFileStreamPath(fname);
        return file.exists();
    }

    // Download an image using HttpURLConnection.
    private Bitmap downloadImage(String imageURL) throws Exception {

        HttpURLConnection connection = null;

        try {
            URL url = new URL(imageURL);

            connection = (HttpURLConnection) url.openConnection();

            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);
            connection.setRequestMethod("GET");
            connection.connect();

            if (connection.getResponseCode() != 200) {
                throw new Exception(
                        "Image HTTP error: "
                                + connection.getResponseCode());
            }

            try (InputStream inputStream =
                         connection.getInputStream()) {

                return BitmapFactory.decodeStream(inputStream);
            }

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // Background task for retrieving weather information.
    private class ForecastQuery
            extends AsyncTask<String, Integer, String> {

        private String currentTemp;
        private String minTemp;
        private String maxTemp;
        private String iconName;

        private Bitmap weatherBitmap;

        @Override
        protected String doInBackground(String... args) {

            HttpURLConnection connection = null;

            try {
                String city = args[0];

                String encodedCity =
                        URLEncoder.encode(city + ",ca", "UTF-8");

                String weatherURL =
                        "https://api.openweathermap.org/data/2.5/weather"
                                + "?q=" + encodedCity
                                + "&APPID=" + API_KEY
                                + "&mode=xml"
                                + "&units=metric";

                Log.i(ACTIVITY_NAME,
                        "Retrieving weather for: " + city);

                URL url = new URL(weatherURL);

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setRequestMethod("GET");
                connection.connect();

                int responseCode = connection.getResponseCode();

                Log.i(ACTIVITY_NAME,
                        "HTTP response code: " + responseCode);

                if (responseCode != 200) {
                    return "Weather API error: " + responseCode;
                }

                // Parse the XML returned by OpenWeatherMap.
                try (InputStream inputStream =
                             connection.getInputStream()) {

                    XmlPullParser parser = Xml.newPullParser();

                    parser.setInput(inputStream, null);

                    int eventType = parser.getEventType();

                    while (eventType != XmlPullParser.END_DOCUMENT) {

                        if (isCancelled()) {
                            return "Cancelled";
                        }

                        if (eventType == XmlPullParser.START_TAG) {

                            String tagName = parser.getName();

                            if ("temperature".equals(tagName)) {

                                currentTemp = parser.getAttributeValue(
                                        null, "value");

                                Log.i(ACTIVITY_NAME,
                                        "Current temperature: "
                                                + currentTemp);

                                publishProgress(25);

                                minTemp = parser.getAttributeValue(
                                        null, "min");

                                Log.i(ACTIVITY_NAME,
                                        "Minimum temperature: "
                                                + minTemp);

                                publishProgress(50);

                                maxTemp = parser.getAttributeValue(
                                        null, "max");

                                Log.i(ACTIVITY_NAME,
                                        "Maximum temperature: "
                                                + maxTemp);

                                publishProgress(75);
                            }

                            if ("weather".equals(tagName)) {

                                iconName = parser.getAttributeValue(
                                        null, "icon");

                                Log.i(ACTIVITY_NAME,
                                        "Weather icon: " + iconName);
                            }
                        }

                        eventType = parser.next();
                    }
                }

                // Verify that the required XML values were found.
                if (currentTemp == null
                        || minTemp == null
                        || maxTemp == null
                        || iconName == null) {

                    return "Incomplete weather information";
                }

                if (!iconName.matches("[0-9]{2}[dn]")) {
                    return "Invalid weather icon";
                }

                String imageFile = iconName + ".png";

                Log.i(ACTIVITY_NAME,
                        "Looking for image: " + imageFile);

                // Load the image from internal storage if available.
                if (fileExistance(imageFile)) {

                    Log.i(ACTIVITY_NAME,
                            "Found image locally: " + imageFile);

                    try (FileInputStream fis =
                                 openFileInput(imageFile)) {

                        weatherBitmap =
                                BitmapFactory.decodeStream(fis);
                    }
                }

                // Download the image if it is not stored locally.
                if (weatherBitmap == null) {

                    Log.i(ACTIVITY_NAME,
                            "Downloading image: " + imageFile);

                    String imageURL =
                            "https://openweathermap.org/img/wn/"
                                    + iconName + ".png";

                    weatherBitmap = downloadImage(imageURL);

                    if (weatherBitmap == null) {
                        return "Unable to download weather image";
                    }

                    // Save the downloaded image to internal storage.
                    try (FileOutputStream outputStream =
                                 openFileOutput(
                                         imageFile,
                                         Context.MODE_PRIVATE)) {

                        weatherBitmap.compress(
                                Bitmap.CompressFormat.PNG,
                                80,
                                outputStream);

                        outputStream.flush();
                    }

                    Log.i(ACTIVITY_NAME,
                            "Image saved locally: " + imageFile);
                }

                publishProgress(100);

                return null;

            } catch (Exception e) {

                Log.e(ACTIVITY_NAME,
                        "Error retrieving weather information", e);

                return "Unable to retrieve weather information";

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        }

        @Override
        protected void onProgressUpdate(Integer... value) {

            super.onProgressUpdate(value);

            progressBar.setVisibility(View.VISIBLE);
            progressBar.setProgress(value[0]);

            Log.i(ACTIVITY_NAME,
                    "Progress: " + value[0] + "%");
        }

        @Override
        protected void onPostExecute(String result) {

            super.onPostExecute(result);

            if (result == null) {

                currentTemperature.setText(
                        "Current Temperature: "
                                + currentTemp + " °C");

                minTemperature.setText(
                        "Minimum Temperature: "
                                + minTemp + " °C");

                maxTemperature.setText(
                        "Maximum Temperature: "
                                + maxTemp + " °C");

                weatherImage.setImageBitmap(weatherBitmap);

                Log.i(ACTIVITY_NAME,
                        "Weather information displayed");

            } else {

                Toast.makeText(
                        WeatherForecast.this,
                        result,
                        Toast.LENGTH_LONG).show();

                Log.e(ACTIVITY_NAME, result);
            }

            progressBar.setVisibility(View.INVISIBLE);

            Log.i(ACTIVITY_NAME, "Progress bar hidden");
        }
    }

    @Override
    protected void onDestroy() {

        if (forecastQuery != null) {
            forecastQuery.cancel(true);
        }

        super.onDestroy();
    }
}