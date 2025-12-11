package com.example.videoshort_firebase;

import android.net.Uri;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.MediaController;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.VideoView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.firebase.ui.database.FirebaseRecyclerAdapter;
import com.firebase.ui.database.FirebaseRecyclerOptions;

public class VideoAdapter extends FirebaseRecyclerAdapter<VideoModel, VideoAdapter.MyViewHolder> {

    public VideoAdapter(@NonNull FirebaseRecyclerOptions<VideoModel> options) {
        super(options);
    }

    @Override
    protected void onBindViewHolder(@NonNull MyViewHolder holder, int pos, @NonNull VideoModel model) {
        try {
            if (model != null && model.url != null && !model.url.isEmpty()) {
                Log.d("VideoAdapter", "Loading video URL: " + model.url);
                
                // Show progress bar
                holder.progressBar.setVisibility(View.VISIBLE);
                
                // Set up MediaController for video controls
                MediaController mediaController = new MediaController(holder.itemView.getContext());
                holder.videoView.setMediaController(mediaController);
                mediaController.setAnchorView(holder.videoView);
                
                // Set video URI
                Uri videoUri = Uri.parse(model.url);
                holder.videoView.setVideoURI(videoUri);
                
                // Set up video listeners
                holder.videoView.setOnPreparedListener(mp -> {
                    holder.progressBar.setVisibility(View.GONE);
                    Log.d("VideoAdapter", "Video prepared, starting playback");
                    holder.videoView.start();
                });
                
                holder.videoView.setOnErrorListener((mp, what, extra) -> {
                    holder.progressBar.setVisibility(View.GONE);
                    Log.e("VideoAdapter", "Video error - what: " + what + ", extra: " + extra + ", URL: " + model.url);
                    Toast.makeText(holder.itemView.getContext(), 
                        "Không thể phát video. Lỗi: " + what, Toast.LENGTH_LONG).show();
                    return true;
                });
                
                holder.videoView.setOnCompletionListener(mp -> {
                    Log.d("VideoAdapter", "Video completed, restarting");
                    holder.videoView.seekTo(0);
                    holder.videoView.start();
                });
                
                // Set title and description if available
                if (holder.titleView != null && model.title != null) {
                    holder.titleView.setText(model.title);
                }
                if (holder.descView != null && model.desc != null) {
                    holder.descView.setText(model.desc);
                }
            } else {
                Log.w("VideoAdapter", "Video model or URL is null/empty");
                holder.progressBar.setVisibility(View.GONE);
            }
        } catch (Exception e) {
            Log.e("VideoAdapter", "Error binding video: ", e);
            holder.progressBar.setVisibility(View.GONE);
            Toast.makeText(holder.itemView.getContext(), 
                "Lỗi tải video: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @NonNull
    @Override
    public MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.single_video_row, parent, false);
        return new MyViewHolder(v);
    }

    class MyViewHolder extends RecyclerView.ViewHolder {
        VideoView videoView;
        TextView titleView, descView;
        ProgressBar progressBar;
        
        public MyViewHolder(@NonNull View itemView) {
            super(itemView);
            videoView = itemView.findViewById(R.id.videoView);
            titleView = itemView.findViewById(R.id.textVideoTitle);
            descView = itemView.findViewById(R.id.textVideoDescription);
            progressBar = itemView.findViewById(R.id.videoProgressBar);
        }
    }
}
