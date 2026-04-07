package com.example.expensetracker;

import okhttp3.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;

public class EVA_AI {

    private static final String API_KEY = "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";

    public interface AIResponse {
        void onResponse(String reply);
        void onError(String error);
    }

    public static void askAI(String userMessage, AIResponse callback) {

        OkHttpClient client = new OkHttpClient();

        try {

            JSONObject json = new JSONObject();
            json.put("model", "meta-llama/llama-3-8b-instruct");

            JSONArray messages = new JSONArray();

// 🔥 SYSTEM PROMPT (makes EVA smarter)
            JSONObject system = new JSONObject();
            system.put("role", "system");
            system.put("content",
                    "You are EVA, an AI for an expense tracker app.\n" +
                            "Extract transaction details.\n" +
                            "Return ONLY in this format:\n" +
                            "{amount: number, type: Income/Expense, category: Food/Travel/Shopping/Other}\n" +
                            "Example:\n" +
                            "User: I spent 300 on pizza\n" +
                            "Response: {amount: 300, type: Expense, category: Food}"
            );

            messages.put(system);

// 👤 USER MESSAGE
            JSONObject user = new JSONObject();
            user.put("role", "user");
            user.put("content", userMessage);

            messages.put(user);

            json.put("messages", messages);

            RequestBody body = RequestBody.create(
                    json.toString(),
                    MediaType.parse("application/json")
            );

            Request request = new Request.Builder()
                    .url("https://openrouter.ai/api/v1/chat/completions")
                    .addHeader("Authorization", "Bearer " + API_KEY)
                    .addHeader("Content-Type", "application/json")
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {

                @Override
                public void onFailure(Call call, IOException e) {
                    callback.onError(e.getMessage());
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {

                    try {
                        String res = response.body().string();

                        JSONObject obj = new JSONObject(res);

// 🔍 Debug (VERY IMPORTANT)
                        System.out.println("EVA RAW RESPONSE: " + res);

                        if (!obj.has("choices")) {

                            if (obj.has("error")) {
                                callback.onError("API Error: " + obj.getJSONObject("error").toString());
                            } else {
                                callback.onError("Invalid API response: " + obj.toString());
                            }

                            return;
                        }

                        JSONArray choices = obj.getJSONArray("choices");

                        if (choices.length() == 0) {
                            callback.onError("No response from AI");
                            return;
                        }

                        JSONObject messageObj = choices.getJSONObject(0).getJSONObject("message");

                        String reply = messageObj.optString("content", "No reply");

                        callback.onResponse(reply);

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