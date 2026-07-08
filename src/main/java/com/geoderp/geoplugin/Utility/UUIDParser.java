package com.geoderp.geoplugin.Utility;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;

public class UUIDParser {
    public static String getUsername(String uuid) {
        String json = UUIDAPICall(uuid);
        if (json == null) {
            return null;
        }
        return readJson(json, "name");
    }

    public static String UUIDAPICall(String uuid){
        int responseCode = -1;
        String json = null;
        try {
            String queryURL = "https://api.mojang.com/user/profile/" + uuid;
            URL url = URI.create(queryURL).toURL();

            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setDoOutput(true);

            responseCode = connection.getResponseCode();
            BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            String line;
            StringBuilder response = new StringBuilder();
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            if (responseCode == 200) {
                return response.toString();
            }
        } catch (Exception e) {
            if (responseCode != 200) {
                System.out.println("INFO:" + responseCode + ": Failed to retrieve username for UUID: " + uuid);
            }
        }

        return json;
    }

    public static String readJson(String json, String key) {
        String searchKey = "\"" + key + "\"";
        int keyIndex = json.indexOf(searchKey);
        if (keyIndex == -1) {
            return null;
        }

        int colonIndex = json.indexOf(":",keyIndex);
        int start = json.indexOf("\"", colonIndex) + 1;
        int end = json.indexOf("\"", start);

        return json.substring(start, end);
    }
}