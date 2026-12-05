package com.tvonline.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.load.model.LazyHeaders;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.tvonline.app.data.ChannelRepository;
import com.tvonline.app.data.PrefsManager;
import com.tvonline.app.model.AppConfig;
import com.tvonline.app.model.Channel;
import com.tvonline.app.ui.ChannelAdapter;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private static final String CAT_ALL = "Todos";
    private static final String CAT_FAV = "Favoritos";
    private static final String IMAGE_UA =
            "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";

    private PrefsManager prefs;
    private ChannelRepository repository;
    private ChannelAdapter adapter;
    private FeaturedAdapter featuredAdapter;
    private CategoryAdapter categoryAdapter;

    private AppConfig currentConfig = new AppConfig();
    private String selectedCategory = CAT_ALL;
    private String searchQuery = "";

    private SwipeRefreshLayout swipeRefresh;
    private ScrollView viewHome;
    private LinearLayout viewChannels, bannerLastChannel;
    private View viewSettings;
    private EditText etSearch;
    private ChipGroup chipGroupCategories;
    private TextView tvLastChannel, tvSyncStatus;
    private TextView txtNavHome, txtNavChannels, txtNavFavs, txtNavSettings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = new PrefsManager(this);
        repository = new ChannelRepository(this, prefs);

        swipeRefresh = findViewById(R.id.swipeRefresh);
        viewHome = findViewById(R.id.viewHome);
        viewChannels = findViewById(R.id.viewChannels);
        viewSettings = findViewById(R.id.viewSettings);
        bannerLastChannel = findViewById(R.id.bannerLastChannel);
        tvLastChannel = findViewById(R.id.tvLastChannel);
        tvSyncStatus = findViewById(R.id.tvSyncStatus);
        etSearch = findViewById(R.id.etSearch);
        chipGroupCategories = findViewById(R.id.chipGroupCategories);

        txtNavHome = findViewById(R.id.txtNavHome);
        txtNavChannels = findViewById(R.id.txtNavChannels);
        txtNavFavs = findViewById(R.id.txtNavFavs);
        txtNavSettings = findViewById(R.id.txtNavSettings);

        RecyclerView rvFeatured = findViewById(R.id.rvFeatured);
        rvFeatured.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        featuredAdapter = new FeaturedAdapter(this::openPlayer);
        rvFeatured.setAdapter(featuredAdapter);

        RecyclerView rvCategories = findViewById(R.id.rvCategories);
        rvCategories.setLayoutManager(new GridLayoutManager(this, 3));
        categoryAdapter = new CategoryAdapter(cat -> {
            selectedCategory = cat;
            showTab(1);
            buildCategoryChips();
            applyFilters();
        });
        rvCategories.setAdapter(categoryAdapter);

        RecyclerView rvChannels = findViewById(R.id.rvChannels);
        rvChannels.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new ChannelAdapter(prefs, new ChannelAdapter.OnChannelActionListener() {
            @Override
            public void onChannelClick(Channel channel) { openPlayer(channel); }
            @Override
            public void onFavoriteToggle(Channel channel) {
                if (CAT_FAV.equals(selectedCategory)) applyFilters();
            }
        });
        rvChannels.setAdapter(adapter);

        ImageButton btnTopSearch = findViewById(R.id.btnTopSearch);
        btnTopSearch.setOnClickListener(v -> {
            if (etSearch.getVisibility() == View.VISIBLE) {
                etSearch.setText("");
                etSearch.setVisibility(View.GONE);
            } else {
                etSearch.setVisibility(View.VISIBLE);
                showTab(1);
                etSearch.requestFocus();
            }
        });

        findViewById(R.id.btnTopFav).setOnClickListener(v -> openFavoritesTab());
        findViewById(R.id.tvSeeAllFeatured).setOnClickListener(v -> {
            selectedCategory = CAT_ALL;
            showTab(1);
            buildCategoryChips();
            applyFilters();
        });

        findViewById(R.id.navHome).setOnClickListener(v -> showTab(0));
        findViewById(R.id.navChannels).setOnClickListener(v -> {
            selectedCategory = CAT_ALL;
            showTab(1);
            buildCategoryChips();
            applyFilters();
        });
        findViewById(R.id.navFavs).setOnClickListener(v -> openFavoritesTab());
        findViewById(R.id.navSettings).setOnClickListener(v -> showTab(3));

        Button btnForceSync = findViewById(R.id.btnForceSync);
        btnForceSync.setOnClickListener(v -> {
            Toast.makeText(this, "Actualizando canales...", Toast.LENGTH_SHORT).show();
            loadData();
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        swipeRefresh.setOnRefreshListener(this::loadData);
        showTab(0);
        loadData();
    }

    private void openFavoritesTab() {
        selectedCategory = CAT_FAV;
        showTab(2);
        buildCategoryChips();
        applyFilters();
    }

    private void showTab(int index) {
        viewHome.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        viewChannels.setVisibility((index == 1 || index == 2) ? View.VISIBLE : View.GONE);
        viewSettings.setVisibility(index == 3 ? View.VISIBLE : View.GONE);

        int active = ContextCompat.getColor(this, R.color.accent);
        int inactive = ContextCompat.getColor(this, R.color.text_secondary);
        txtNavHome.setTextColor(index == 0 ? active : inactive);
        txtNavChannels.setTextColor(index == 1 ? active : inactive);
        txtNavFavs.setTextColor(index == 2 ? active : inactive);
        txtNavSettings.setTextColor(index == 3 ? active : inactive);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateLastChannelBanner();
    }

    private void loadData() {
        swipeRefresh.setRefreshing(true);
        repository.loadConfig((config, fromRemote) -> {
            swipeRefresh.setRefreshing(false);
            currentConfig = config;
            tvSyncStatus.setText("Canales cargados: " + config.channels.size()
                    + (fromRemote ? " (Actualizado desde GitHub)" : " (Modo caché/local)"));

            List<Channel> featured = config.channels.subList(0, Math.min(10, config.channels.size()));
            featuredAdapter.setItems(featured);

            Set<String> cats = new LinkedHashSet<>();
            cats.add(CAT_ALL);
            for (Channel ch : config.channels) {
                if (ch.category != null && !ch.category.isEmpty()) cats.add(ch.category);
            }
            cats.add(CAT_FAV);
            categoryAdapter.setItems(new ArrayList<>(cats));

            buildCategoryChips();
            applyFilters();
            updateLastChannelBanner();
        });
    }

    private void buildCategoryChips() {
        chipGroupCategories.removeAllViews();
        Set<String> categories = new LinkedHashSet<>();
        categories.add(CAT_ALL);
        categories.add(CAT_FAV);
        for (Channel ch : currentConfig.channels) {
            if (ch.category != null && !ch.category.isEmpty()) categories.add(ch.category);
        }

        for (String cat : categories) {
            Chip chip = new Chip(this);
            chip.setText(cat);
            chip.setCheckable(true);
            chip.setChecked(cat.equals(selectedCategory));
            chip.setOnClickListener(v -> {
                selectedCategory = cat;
                applyFilters();
            });
            chipGroupCategories.addView(chip);
        }
    }

    private void applyFilters() {
        List<Channel> filtered = new ArrayList<>();
        for (Channel ch : currentConfig.channels) {
            boolean matchesCat = CAT_ALL.equals(selectedCategory)
                    || (CAT_FAV.equals(selectedCategory) && prefs.isFavorite(ch.id))
                    || selectedCategory.equalsIgnoreCase(ch.category);

            boolean matchesQuery = searchQuery.isEmpty()
                    || (ch.name != null && ch.name.toLowerCase(Locale.ROOT).contains(searchQuery));

            if (matchesCat && matchesQuery) filtered.add(ch);
        }
        adapter.setItems(filtered);
    }

    private void updateLastChannelBanner() {
        String lastId = prefs.getLastChannelId();
        if (lastId == null || currentConfig.channels.isEmpty()) {
            bannerLastChannel.setVisibility(View.GONE);
            return;
        }
        for (Channel ch : currentConfig.channels) {
            if (lastId.equals(ch.id)) {
                tvLastChannel.setText("Continuar viendo: " + ch.name);
                bannerLastChannel.setVisibility(View.VISIBLE);
                bannerLastChannel.setOnClickListener(v -> openPlayer(ch));
                return;
            }
        }
        bannerLastChannel.setVisibility(View.GONE);
    }

    private void openPlayer(Channel channel) {
        prefs.setLastChannelId(channel.id);
        Intent intent = new Intent(this, PlayerActivity.class);
        intent.putExtra("channel", channel);
        intent.putExtra("script_url", currentConfig.scriptUrl);
        intent.putExtra("base_origin", currentConfig.baseOrigin);
        intent.putStringArrayListExtra("blocked_domains", currentConfig.blockedDomains);
        startActivity(intent);
    }

    // Adaptador horizontal de Destacados
    static class FeaturedAdapter extends RecyclerView.Adapter<FeaturedAdapter.VH> {
        interface OnClick { void onClick(Channel c); }
        private final List<Channel> items = new ArrayList<>();
        private final OnClick listener;
        FeaturedAdapter(OnClick l) { this.listener = l; }
        void setItems(List<Channel> list) { items.clear(); items.addAll(list); notifyDataSetChanged(); }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_featured, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            Channel ch = items.get(pos);
            h.name.setText(ch.name);
            if (ch.logo != null && !ch.logo.isEmpty()) {
                GlideUrl url = new GlideUrl(ch.logo, new LazyHeaders.Builder().addHeader("User-Agent", IMAGE_UA).build());
                Glide.with(h.logo.getContext()).load(url).fitCenter().into(h.logo);
            }
            h.itemView.setOnClickListener(v -> listener.onClick(ch));
        }

        @Override public int getItemCount() { return items.size(); }
        static class VH extends RecyclerView.ViewHolder {
            ImageView logo; TextView name;
            VH(View v) { super(v); logo = v.findViewById(R.id.ivFeaturedLogo); name = v.findViewById(R.id.tvFeaturedName); }
        }
    }

    // Adaptador de Categorías (3 columnas)
    static class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.VH> {
        interface OnClick { void onClick(String cat); }
        private final List<String> items = new ArrayList<>();
        private final OnClick listener;
        CategoryAdapter(OnClick l) { this.listener = l; }
        void setItems(List<String> list) { items.clear(); items.addAll(list); notifyDataSetChanged(); }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_category, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            String cat = items.get(pos);
            h.name.setText(cat);
            String lower = cat.toLowerCase(Locale.ROOT);
            if (lower.contains("deport")) h.icon.setText("⚽");
            else if (lower.contains("fav")) h.icon.setText("⭐");
            else if (lower.contains("pel") || lower.contains("cine")) h.icon.setText("🎬");
            else if (lower.contains("notic")) h.icon.setText("📰");
            else if (lower.contains("infan")) h.icon.setText("🧸");
            else if (lower.contains("todo")) h.icon.setText("📺");
            else h.icon.setText("🌐");
            h.itemView.setOnClickListener(v -> listener.onClick(cat));
        }

        @Override public int getItemCount() { return items.size(); }
        static class VH extends RecyclerView.ViewHolder {
            TextView icon, name;
            VH(View v) { super(v); icon = v.findViewById(R.id.tvCatIcon); name = v.findViewById(R.id.tvCatName); }
        }
    }
}
