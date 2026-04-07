package com.example.expensetracker;

import okhttp3.*;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.IOException;

public class DeepSeekHelper {

    private static final String API_KEY = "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";

    public interface AIResponseCallback {
        void onSuccess(int amount, String type, String category);
        void onError(String error);
    }

    public static void processText(String userText, AIResponseCallback callback) {

        OkHttpClient client = new OkHttpClient();

        try {
            JSONObject json = new JSONObject();

            json.put("model", "mistralai/mistral-7b-instruct:free");

            String prompt = "Extract expense details from: " + userText +
                    ". Return ONLY JSON like {\"amount\":100,\"type\":\"Expense\",\"category\":\"Food\"}";

            JSONArray messages = new JSONArray();
            JSONObject msg = new JSONObject();
            msg.put("role", "user");
            msg.put("content", prompt);

            messages.put(msg);
            json.put("messages", messages);

            RequestBody body = RequestBody.create(
                    json.toString(),
                    MediaType.parse("application/json")
            );

            Request request = new Request.Builder()
                    .url("https://openrouter.ai/api/v1/chat/completions")
                    .addHeader("Authorization", "Bearer " + API_KEY)
                    .addHeader("HTTP-Referer", "https://yourapp.com")
                    .addHeader("X-Title", "ExpenseTracker")
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {

                @Override
                public void onFailure(Call call, IOException e) {
                    callback.onError(e.getMessage());
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {

                    String res = response.body().string();

                    try {
                        JSONObject obj = new JSONObject(res);
                        String content = obj
                                .getJSONArray("choices")
                                .getJSONObject(0)
                                .getJSONObject("message")
                                .getString("content");

                        // 🔥 Clean JSON (important for free model)
                        content = content.replace("```json", "")
                                .replace("```", "")
                                .trim();

                        JSONObject data = new JSONObject(content);

                        int amount = data.getInt("amount");
                        String type = data.getString("type");
                        String category = data.getString("category");

                        callback.onSuccess(amount, type, category);

                    } catch (Exception e) {
                        callback.onError("Parsing error: " + e.getMessage());
                    }
                }
            });

        } catch (Exception e) {
            callback.onError(e.getMessage());
        }
    }
}