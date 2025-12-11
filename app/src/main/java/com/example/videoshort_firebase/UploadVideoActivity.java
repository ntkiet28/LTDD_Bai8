package com.example.videoshort_firebase;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.google.firebase.database.FirebaseDatabase;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Map;

public class UploadVideoActivity extends AppCompatActivity {

    Uri videoUri;
    Button choose, upload, btnBack;
    ProgressBar progressBar;
    TextView statusText;
    
    // Modern Activity Result API
    ActivityResultLauncher<String> videoPickerLauncher = registerForActivityResult(
        new ActivityResultContracts.GetContent(),
        uri -> {
            if (uri != null) {
                videoUri = uri;
                statusText.setText("Video đã chọn: " + uri.getLastPathSegment());
                upload.setEnabled(true);
                Log.d("UploadActivity", "Video selected: " + uri.toString());
            } else {
                statusText.setText("Không chọn video nào");
                upload.setEnabled(false);
            }
        }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upload_video);

        choose = findViewById(R.id.btnChoose);
        upload = findViewById(R.id.btnUpload);
        btnBack = findViewById(R.id.btnBack);
        progressBar = findViewById(R.id.progressBar);
        statusText = findViewById(R.id.statusText);
        
        // Initially disable upload button
        upload.setEnabled(false);
        progressBar.setVisibility(View.GONE);
        statusText.setText("Hãy chọn video để upload");

        choose.setOnClickListener(v -> {
            Log.d("UploadActivity", "Opening video picker");
            videoPickerLauncher.launch("video/*");
        });

        upload.setOnClickListener(v -> uploadVideoToCloudinary());
        
        btnBack.setOnClickListener(v -> {
            finish(); // Go back to previous activity
        });
    }



    private void uploadVideoToCloudinary() {
        if (videoUri == null) {
            Toast.makeText(this, "Chưa chọn video", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show loading UI
        progressBar.setVisibility(View.VISIBLE);
        statusText.setText("Đang upload video...");
        upload.setEnabled(false);
        choose.setEnabled(false);
        
        Log.d("UploadActivity", "Starting upload for: " + videoUri.toString());

        Cloudinary cloudinary = CloudinaryUtils.getCloudinary();

        new Thread(() -> {
            try {
                runOnUiThread(() -> statusText.setText("Đang chuẩn bị file..."));
                
                // Create temp file from URI
                File tempFile = createTempFileFromUri(videoUri);
                
                runOnUiThread(() -> statusText.setText("Đang upload lên Cloudinary..."));
                
                Map result = cloudinary.uploader().upload(
                        tempFile,
                        ObjectUtils.asMap(
                            "resource_type", "video",
                            "quality", "auto",
                            "format", "mp4",
                            "fetch_format", "mp4",
                            "video_codec", "h264",
                            "audio_codec", "aac"
                        )
                );
                
                // Clean up temp file
                if (tempFile.exists()) {
                    tempFile.delete();
                }

                String videoUrl = result.get("url").toString();
                
                // Ensure HTTPS and proper format
                if (videoUrl.startsWith("http://")) {
                    videoUrl = videoUrl.replace("http://", "https://");
                }
                
                // Force mp4 extension in URL if not present
                if (!videoUrl.contains(".mp4")) {
                    videoUrl = videoUrl.replaceFirst("(\\.[a-zA-Z0-9]+)?$", ".mp4");
                }
                
                Log.d("UploadActivity", "Cloudinary upload successful: " + videoUrl);
                Log.d("UploadActivity", "Video info: " + result.toString());

                runOnUiThread(() -> statusText.setText("Đang kiểm tra video URL..."));

                runOnUiThread(() -> statusText.setText("Đang lưu vào Firebase..."));

                // Lưu URL vào Firebase
                FirebaseDatabase.getInstance().getReference("videos")
                        .push()
                        .setValue(new VideoModel("Video Upload", "Video được upload từ app", videoUrl))
                        .addOnSuccessListener(aVoid -> {
                            Log.d("UploadActivity", "Firebase save successful");
                            runOnUiThread(() -> {
                                progressBar.setVisibility(View.GONE);
                                statusText.setText("Upload thành công!");
                                Toast.makeText(this, "Video đã được upload thành công!", Toast.LENGTH_LONG).show();
                                
                                // Go back to MainActivity after 2 seconds
                                statusText.postDelayed(() -> {
                                    Intent intent = new Intent(this, MainActivity.class);
                                    startActivity(intent);
                                    finish();
                                }, 2000);
                            });
                        })
                        .addOnFailureListener(e -> {
                            Log.e("UploadActivity", "Firebase save failed", e);
                            runOnUiThread(() -> {
                                progressBar.setVisibility(View.GONE);
                                statusText.setText("Lỗi lưu Firebase: " + e.getMessage());
                                Toast.makeText(this, "Lỗi lưu vào Firebase: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                resetUI();
                            });
                        });            } catch (Exception e) {
                Log.e("UploadActivity", "Upload failed", e);
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    statusText.setText("Lỗi upload: " + e.getMessage());
                    Toast.makeText(this, "Lỗi upload video: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    resetUI();
                });
            }
        }).start();
    }
    
    private void resetUI() {
        upload.setEnabled(videoUri != null);
        choose.setEnabled(true);
    }
    
    private File createTempFileFromUri(Uri uri) throws Exception {
        InputStream inputStream = getContentResolver().openInputStream(uri);
        if (inputStream == null) {
            throw new Exception("Không thể mở file video");
        }
        
        // Create temp file in cache directory
        File tempFile = new File(getCacheDir(), "temp_video_" + System.currentTimeMillis() + ".mp4");
        
        FileOutputStream outputStream = new FileOutputStream(tempFile);
        byte[] buffer = new byte[8192];
        int bytesRead;
        
        while ((bytesRead = inputStream.read(buffer)) != -1) {
            outputStream.write(buffer, 0, bytesRead);
        }
        
        inputStream.close();
        outputStream.close();
        
        Log.d("UploadActivity", "Temp file created: " + tempFile.getAbsolutePath() + " (Size: " + tempFile.length() + " bytes)");
        return tempFile;
    }

}
