package com.tvonline.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.load.model.LazyHeaders;
import com.tvonline.app.R;
import com.tvonline.app.data.PrefsManager;
import com.tvonline.app.model.Channel;

import java.util.ArrayList;
import java.util.List;

public class ChannelAdapter extends RecyclerView.Adapter<ChannelAdapter.ViewHolder> {

    private static final String IMAGE_UA =
            "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";

    public interface OnChannelActionListener {
        void onChannelClick(Channel channel);
        void onFavoriteToggle(Channel channel);
    }

    private final List<Channel> items = new ArrayList<>();
    private final PrefsManager prefs;
    private final OnChannelActionListener listener;

    public ChannelAdapter(PrefsManager prefs, OnChannelActionListener listener) {
        this.prefs = prefs;
        this.listener = listener;
    }

    public void setItems(List<Channel> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_channel, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Channel channel = items.get(position);
        holder.tvName.setText(channel.name);
        holder.tvCategory.setText(channel.category);

        if (channel.logo != null && !channel.logo.trim().isEmpty()) {
            GlideUrl glideUrl = new GlideUrl(
                    channel.logo.trim(),
                    new LazyHeaders.Builder().addHeader("User-Agent", IMAGE_UA).build()
            );
            Glide.with(holder.ivLogo.getContext())
                    .load(glideUrl)
                    .fitCenter()
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .into(holder.ivLogo);
        } else {
            holder.ivLogo.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        boolean isFav = prefs.isFavorite(channel.id);
        holder.btnFavorite.setImageResource(
                isFav ? android.R.drawable.btn_star_big_on : android.R.drawable.btn_star_big_off
        );

        holder.itemView.setOnClickListener(v -> listener.onChannelClick(channel));
        holder.btnFavorite.setOnClickListener(v -> {
            prefs.toggleFavorite(channel.id);
            notifyItemChanged(holder.getBindingAdapterPosition());
            listener.onFavoriteToggle(channel);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivLogo;
        TextView tvName, tvCategory;
        ImageButton btnFavorite;

        ViewHolder(View itemView) {
            super(itemView);
            ivLogo = itemView.findViewById(R.id.ivLogo);
            tvName = itemView.findViewById(R.id.tvName);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            btnFavorite = itemView.findViewById(R.id.btnFavorite);
        }
    }
}
