package com.example.videoshort_firebase;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.firebase.ui.database.FirebaseRecyclerOptions;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class MainActivity extends AppCompatActivity {

    ViewPager2 viewPager;
    VideoAdapter adapter;
    FirebaseAuth auth;
    ProgressBar progressBar;
    TextView emptyText;
    LinearLayout emptyLayout;
    Button btnUpload, btnLogout;
    FloatingActionButton fabUpload;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        try {
            // Initialize Firebase
            FirebaseApp.initializeApp(this);
            auth = FirebaseAuth.getInstance();
            
            // Check if user is logged in
            FirebaseUser currentUser = auth.getCurrentUser();
            if (currentUser == null) {
                // User not logged in, redirect to SignupActivity first
                Toast.makeText(this, "Hãy tạo tài khoản hoặc đăng nhập", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, SignupActivity.class);
                startActivity(intent);
                finish();
                return;
            }
            
            setContentView(R.layout.activity_main);

            // Initialize views
            viewPager = findViewById(R.id.vpager);
            progressBar = findViewById(R.id.progressBar);
            emptyText = findViewById(R.id.emptyText);
            emptyLayout = findViewById(R.id.emptyLayout);
            btnUpload = findViewById(R.id.btnUpload);
            btnLogout = findViewById(R.id.btnLogout);
            fabUpload = findViewById(R.id.fabUpload);

            setupButtons();
            setupVideoAdapter();
            
        } catch (Exception e) {
            Log.e("MainActivity", "Error in onCreate: ", e);
            Toast.makeText(this, "Lỗi khởi tạo app: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void setupButtons() {
        btnLogout.setOnClickListener(v -> {
            auth.signOut();
            Toast.makeText(this, "Đã đăng xuất", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, SignupActivity.class);
            startActivity(intent);
            finish();
        });
        
        btnUpload.setOnClickListener(v -> {
            Intent intent = new Intent(this, UploadVideoActivity.class);
            startActivity(intent);
        });
        
        fabUpload.setOnClickListener(v -> {
            Intent intent = new Intent(this, UploadVideoActivity.class);
            startActivity(intent);
        });
    }
    
    private void setupVideoAdapter() {
        try {
            // Show loading
            progressBar.setVisibility(View.VISIBLE);
            viewPager.setVisibility(View.GONE);
            emptyText.setVisibility(View.GONE);
            
            // Log current user for debugging
            FirebaseUser currentUser = auth.getCurrentUser();
            Log.d("MainActivity", "Current user: " + (currentUser != null ? currentUser.getEmail() : "null"));
            
            Query q = FirebaseDatabase.getInstance().getReference("videos");

            FirebaseRecyclerOptions<VideoModel> opt =
                    new FirebaseRecyclerOptions.Builder<VideoModel>()
                            .setQuery(q, VideoModel.class)
                            .build();

            adapter = new VideoAdapter(opt) {
                @Override
                public void onDataChanged() {
                    super.onDataChanged();
                    // Hide loading when data is loaded
                    progressBar.setVisibility(View.GONE);
                    
                    if (getItemCount() == 0) {
                        emptyLayout.setVisibility(View.VISIBLE);
                        viewPager.setVisibility(View.GONE);
                    } else {
                        emptyLayout.setVisibility(View.GONE);
                        viewPager.setVisibility(View.VISIBLE);
                    }
                }
                
                @Override
                public void onError(DatabaseError error) {
                    super.onError(error);
                    Log.e("MainActivity", "Firebase error: " + error.getMessage());
                    Log.e("MainActivity", "Error code: " + error.getCode());
                    Log.e("MainActivity", "Error details: " + error.getDetails());
                    
                    progressBar.setVisibility(View.GONE);
                    
                    // Handle database errors
                    if (error.getCode() == DatabaseError.PERMISSION_DENIED) {
                        emptyText.setText("Quyền truy cập bị từ chối\n\nVui lòng kiểm tra Firebase Database Rules");
                        Toast.makeText(MainActivity.this, "Lỗi quyền truy cập Firebase Database", Toast.LENGTH_LONG).show();
                    } else {
                        emptyText.setText("Lỗi tải video: " + error.getMessage());
                        Toast.makeText(MainActivity.this, "Lỗi Firebase: " + error.getMessage(), Toast.LENGTH_LONG).show();
                    }
                    emptyLayout.setVisibility(View.VISIBLE);
                }
            };
            
            viewPager.setAdapter(adapter);
            
        } catch (Exception e) {
            Log.e("MainActivity", "Error setting up video adapter: ", e);
            progressBar.setVisibility(View.GONE);
            emptyText.setText("Lỗi khởi tạo: " + e.getMessage());
            emptyLayout.setVisibility(View.VISIBLE);
            Toast.makeText(this, "Không thể tải video", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (adapter != null) {
            adapter.startListening();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (adapter != null) {
            adapter.stopListening();
        }
    }
}
