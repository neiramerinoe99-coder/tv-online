package com.tvonline.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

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

    private PrefsManager prefs;
    private ChannelRepository repository;
    private ChannelAdapter adapter;

    private AppConfig currentConfig = new AppConfig();
    private String selectedCategory = CAT_ALL;
    private String searchQuery = "";

    private SwipeRefreshLayout swipeRefresh;
    private ChipGroup chipGroupCategories;
    private LinearLayout bannerLastChannel;
    private TextView tvLastChannel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = new PrefsManager(this);
        repository = new ChannelRepository(this, prefs);

        swipeRefresh = findViewById(R.id.swipeRefresh);
        chipGroupCategories = findViewById(R.id.chipGroupCategories);
        bannerLastChannel = findViewById(R.id.bannerLastChannel);
        tvLastChannel = findViewById(R.id.tvLastChannel);
        EditText etSearch = findViewById(R.id.etSearch);
        RecyclerView rvChannels = findViewById(R.id.rvChannels);

        rvChannels.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new ChannelAdapter(prefs, new ChannelAdapter.OnChannelActionListener() {
            @Override
            public void onChannelClick(Channel channel) {
                openPlayer(channel);
            }

            @Override
            public void onFavoriteToggle(Channel channel) {
                if (CAT_FAV.equals(selectedCategory)) {
                    applyFilters();
                }
            }
        });
        rvChannels.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        swipeRefresh.setOnRefreshListener(this::loadData);
        loadData();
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
            if (ch.category != null && !ch.category.isEmpty()) {
                categories.add(ch.category);
            }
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

            if (matchesCat && matchesQuery) {
                filtered.add(ch);
            }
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
}
