package com.example.videoshort_firebase;

import android.content.Context;
import android.net.Uri;
import android.util.Log;
import android.widget.Toast;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;

public class VideoUrlValidator {
    private static final String TAG = "VideoUrlValidator";
    
    public static void validateVideoUrl(String videoUrl, Context context, ValidationCallback callback) {
        if (videoUrl == null || videoUrl.isEmpty()) {
            callback.onResult(false, "URL rỗng");
            return;
        }
        
        new Thread(() -> {
            try {
                URL url = new URL(videoUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("HEAD");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                
                int responseCode = connection.getResponseCode();
                String contentType = connection.getContentType();
                
                Log.d(TAG, "URL: " + videoUrl);
                Log.d(TAG, "Response Code: " + responseCode);
                Log.d(TAG, "Content Type: " + contentType);
                
                boolean isValid = responseCode == 200 && 
                    (contentType != null && contentType.startsWith("video/"));
                
                if (context != null) {
                    ((android.app.Activity) context).runOnUiThread(() -> 
                        callback.onResult(isValid, 
                            isValid ? "URL hợp lệ" : "URL không hợp lệ: " + responseCode + " - " + contentType)
                    );
                } else {
                    callback.onResult(isValid, 
                        isValid ? "URL hợp lệ" : "URL không hợp lệ: " + responseCode + " - " + contentType);
                }
                
                connection.disconnect();
            } catch (IOException e) {
                Log.e(TAG, "Error validating URL: " + videoUrl, e);
                if (context != null) {
                    ((android.app.Activity) context).runOnUiThread(() -> 
                        callback.onResult(false, "Lỗi kết nối: " + e.getMessage())
                    );
                } else {
                    callback.onResult(false, "Lỗi kết nối: " + e.getMessage());
                }
            }
        }).start();
    }
    
    public interface ValidationCallback {
        void onResult(boolean isValid, String message);
    }
}