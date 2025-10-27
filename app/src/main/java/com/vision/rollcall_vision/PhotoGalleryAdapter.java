package com.vision.rollcall_vision;

import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PhotoGalleryAdapter extends RecyclerView.Adapter<PhotoGalleryAdapter.PhotoViewHolder> {

    private List<Bitmap> photos;
    private OnPhotoRemoveListener removeListener;

    public interface OnPhotoRemoveListener {
        void onRemove(int position);
    }

    public PhotoGalleryAdapter(List<Bitmap> photos, OnPhotoRemoveListener removeListener) {
        this.photos = photos;
        this.removeListener = removeListener;
    }

    @NonNull
    @Override
    public PhotoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_photo_thumbnail, parent, false);
        return new PhotoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PhotoViewHolder holder, int position) {
        Bitmap bitmap = photos.get(position);
        holder.imageView.setImageBitmap(bitmap);
        holder.removeButton.setOnClickListener(v -> removeListener.onRemove(position));
    }

    @Override
    public int getItemCount() {
        return photos.size();
    }

    static class PhotoViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        ImageButton removeButton;

        PhotoViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.photoThumbnail);
            removeButton = itemView.findViewById(R.id.removePhotoButton);
        }
    }
}
