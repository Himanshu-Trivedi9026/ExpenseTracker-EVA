package com.example.expensetracker;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.*;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.Button;
import android.view.inputmethod.InputMethodManager;

public class EVAFloatingService extends Service {

    private WindowManager windowManager;
    private View floatingView;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        floatingView = LayoutInflater.from(this).inflate(R.layout.floating_eva, null);

        int LAYOUT_FLAG = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                LAYOUT_FLAG,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 0;
        params.y = 300;

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        windowManager.addView(floatingView, params);

        ImageView bubble = floatingView.findViewById(R.id.evaBubble);

        // Click → open voice assistant
        bubble.setOnClickListener(v -> showChatPopup());

        // Dragging feature
        bubble.setOnTouchListener(new View.OnTouchListener() {

            int initialX, initialY;
            float initialTouchX, initialTouchY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {

                switch (event.getAction()) {

                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        return false; // 🔥 IMPORTANT

                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX + (int) (event.getRawX() - initialTouchX);
                        params.y = initialY + (int) (event.getRawY() - initialTouchY);
                        windowManager.updateViewLayout(floatingView, params);
                        return true;

                    case MotionEvent.ACTION_UP:
                        v.performClick();
                        return false;
                }

                return false;
            }
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (floatingView != null && floatingView.getWindowToken() != null) {
            windowManager.removeView(floatingView);
        }
    }
    private View chatView;

    private void showChatPopup() {

        if (chatView != null) return; // prevent multiple popups

        chatView = LayoutInflater.from(this).inflate(R.layout.eva_chat_popup, null);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                600,
                800,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.CENTER;

        windowManager.addView(chatView, params);
        chatView.setClickable(true);
        chatView.setFocusable(true);
        chatView.setOnClickListener(v -> {
            // block clicks from passing through
        });

        chatView.setOnTouchListener((v, event) -> {

            if (event.getAction() == MotionEvent.ACTION_OUTSIDE) {
                windowManager.removeView(chatView);
                chatView = null;
                return true;
            }

            return false;
        });

        EditText etMessage = chatView.findViewById(R.id.etMessage);

        etMessage.requestFocus();

        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        imm.toggleSoftInput(InputMethodManager.SHOW_FORCED, 0);

        // Views
        TextView tvChat = chatView.findViewById(R.id.tvChat);

        Button btnSend = chatView.findViewById(R.id.btnSend);

        btnSend.setOnClickListener(v -> {

            String userMsg = etMessage.getText().toString().trim();

            if (userMsg.isEmpty()) return;

            tvChat.append("\nYou: " + userMsg);

            // 🔥 Dummy AI response (we upgrade later)
            tvChat.append("\nEVA: typing...\n");

            EVA_AI.askAI(userMsg, new EVA_AI.AIResponse() {

                @Override
                public void onResponse(String reply) {

                    tvChat.post(() -> {

                        tvChat.append("\nEVA: " + reply + "\n");

                        // 🔥 AUTO SAVE LOGIC
                        if (parseAndExtract(reply)) {

                            DatabaseHelper db = new DatabaseHelper(EVAFloatingService.this);

                            db.insertTransaction(
                                    extractedAmount,
                                    extractedType,
                                    extractedCategory,
                                    "EVA AI"
                            );

                            tvChat.append("\n✅ Saved: ₹" + extractedAmount + " (" + extractedCategory + ")\n");

                        } else {
                            tvChat.append("\n⚠ Could not detect transaction\n");
                        }
                    });
                }

                @Override
                public void onError(String error) {

                    tvChat.post(() -> {
                        tvChat.append("\nEVA Error: " + error + "\n");
                    });
                }
            });

            etMessage.setText("");
        });

        // Close on long press
        chatView.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_OUTSIDE) {
                if (chatView != null) {
                    windowManager.removeView(chatView);
                    chatView = null;
                }
                return true;
            }
            return false;
        });
    }
    private String getEVAResponse(String input) {

        input = input.toLowerCase();

        if (input.contains("expense")) return "You are spending quite a lot lately!";
        if (input.contains("food")) return "Food expenses detected 🍔";
        if (input.contains("travel")) return "Travel cost noted ✈️";
        if (input.contains("hello")) return "Hello! How can I help? 😊";

        return "I'm learning... 🤖";
    }

    private int extractedAmount = 0;
    private String extractedType = "Expense";
    private String extractedCategory = "Other";

    private boolean parseAndExtract(String reply) {

        extractedAmount = 0;
        extractedType = "Expense";
        extractedCategory = "Other";

        try {
            reply = reply.replace("{", "").replace("}", "");

            String[] parts = reply.split(",");

            for (String part : parts) {

                if (part.contains("amount")) {
                    String num = part.replaceAll("[^0-9]", "");
                    if (!num.isEmpty()) {
                        extractedAmount = Integer.parseInt(num);
                    }
                }

                if (part.toLowerCase().contains("income"))
                    extractedType = "Income";

                if (part.toLowerCase().contains("expense"))
                    extractedType = "Expense";

                if (part.toLowerCase().contains("food"))
                    extractedCategory = "Food";
                else if (part.toLowerCase().contains("travel"))
                    extractedCategory = "Travel";
                else if (part.toLowerCase().contains("shopping"))
                    extractedCategory = "Shopping";
                else
                    extractedCategory = "Other";
            }

            return extractedAmount > 0;

        } catch (Exception e) {
            return false;
        }
    }
}