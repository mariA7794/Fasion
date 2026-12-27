
package com.example.fasion;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fasion.activities.CartActivity;
import com.example.fasion.activities.FavoritesActivity;
import com.example.fasion.activities.ProfileActivity;
import com.example.fasion.adapters.ProductAdapter;
import com.example.fasion.database.DatabaseHelper;
import com.example.fasion.models.Product;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigation;
    private ProductAdapter adapter;

    private final List<Product> allProducts = new ArrayList<>();
    private final List<Product> displayedProducts = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);

        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);

        DatabaseHelper databaseHelper = new DatabaseHelper(this);
        databaseHelper.getWritableDatabase();

        RecyclerView productsRecyclerView =
                findViewById(R.id.productsRecyclerView);

        productsRecyclerView.setLayoutManager(
                new GridLayoutManager(this, 2)
        );

        allProducts.add(new Product(1, "Базовая футболка",
                "Повседневная футболка", 799,
                "Одежда", "M", "Белый"));

        allProducts.add(new Product(2, "Женский свитер",
                "Мягкий уютный свитер", 2990,
                "Одежда", "S", "Бежевый"));

        allProducts.add(new Product(3, "Классические брюки",
                "Брюки свободного кроя", 3559,
                "Одежда", "M", "Коричневый"));

        allProducts.add(new Product(4, "Сумка",
                "Стильная повседневная сумка", 2550,
                "Аксессуары", "One size", "Бежевый"));

        allProducts.add(new Product(10, "MIXIT Stop Acne Face Serum",
                "Сыворотка для ухода за кожей", 1290,
                "Уход за кожей", "30 мл", "Розовый"));

        allProducts.add(new Product(6, "Round Lab 1025 Dokdo Cleanser",
                "Очищающая пенка для умывания", 1335,
                "Уход за кожей", "150 мл", "Белый и голубой"));

        allProducts.add(new Product(7, "INFLUENCE Hydra Foundation",
                "Увлажняющая тональная основа", 709,
                "Косметика", "30 мл", "Бежевый"));

        allProducts.add(new Product(8, "KIKO Milano Lip Gloss",
                "Блеск для губ", 400,
                "Косметика", "6 мл", "Розовый"));

        allProducts.add(new Product(9, "Maybelline Lash Sensational Sky High",
                "Тушь для ресниц", 990,
                "Косметика", "7,2 мл", "Розовый"));

        allProducts.add(new Product(5, "AXIS-Y Dark Spot Correcting Glow Serum",
                "Сыворотка для ежедневного ухода за кожей", 449,
                "Уход за кожей", "30 мл", "Зелёный и белый"));

        displayedProducts.addAll(allProducts);

        adapter = new ProductAdapter(displayedProducts);
        productsRecyclerView.setAdapter(adapter);

        EditText searchField = findViewById(R.id.searchField);

        searchField.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                filterProducts(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        bottomNavigation = findViewById(R.id.bottomNavigation);

        bottomNavigation.setOnItemSelectedListener(item -> {

            int id = item.getItemId();

            if (id == R.id.nav_home) {
                return true;
            }

            if (id == R.id.nav_favorites) {
                startActivity(new Intent(this, FavoritesActivity.class));
                return true;
            }

            if (id == R.id.nav_cart) {
                startActivity(new Intent(this, CartActivity.class));
                return true;
            }

            if (id == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                return true;
            }

            return false;
        });

        productsRecyclerView.addOnScrollListener(
                new RecyclerView.OnScrollListener() {

                    @Override
                    public void onScrolled(
                            RecyclerView recyclerView, int dx, int dy) {

                        super.onScrolled(recyclerView, dx, dy);

                        if (dy > 5) {
                            bottomNavigation.animate()
                                    .translationY(bottomNavigation.getHeight())
                                    .setDuration(200)
                                    .start();

                        } else if (dy < -5) {
                            bottomNavigation.animate()
                                    .translationY(0)
                                    .setDuration(200)
                                    .start();
                        }
                    }
                }
        );
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void filterProducts(String query) {

        displayedProducts.clear();

        String search = query.toLowerCase(Locale.ROOT).trim();

        if (search.isEmpty()) {
            displayedProducts.addAll(allProducts);
            adapter.notifyDataSetChanged();
            return;
        }

        for (Product product : allProducts) {

            String name = product.getName().toLowerCase(Locale.ROOT);
            String description = product.getDescription().toLowerCase(Locale.ROOT);
            String category = product.getCategory().toLowerCase(Locale.ROOT);

            String searchableText = name + " " + description + " " + category;

            boolean matches = searchableText.contains(search);

            // Поиск по синонимам

            if (search.contains("штан") || search.contains("брюк")
                    || search.contains("джинс")) {
                matches = name.contains("брюк");
            }

            if (search.contains("крем") || search.contains("уход")
                    || search.contains("сыворот")) {
                matches = category.contains("уход")
                        || name.contains("serum")
                        || description.contains("сыворот");
            }

            if (search.contains("футбол")) {
                matches = name.contains("футбол");
            }

            if (search.contains("свитер") || search.contains("кофт")
                    || search.contains("джемпер")) {
                matches = name.contains("свитер");
            }

            if (search.contains("сумк")) {
                matches = name.contains("сумк");
            }

            if (search.contains("туш") || search.contains("ресниц")
                    || search.contains("тушь")) {
                matches = name.contains("maybelline")
                        || description.contains("тушь");
            }

            if (search.contains("блеск") || search.contains("помад")
                    || search.contains("губ")) {
                matches = name.contains("kiko")
                        || description.contains("блеск");
            }

            if (search.contains("тонал")) {
                matches = name.contains("foundation")
                        || description.contains("тональную");
            }

            if (search.contains("пенк") || search.contains("умыван")
                    || search.contains("очищен")) {
                matches = name.contains("round lab")
                        || description.contains("пенку");
            }

            if (search.contains("космет")) {
                matches = category.contains("косметика");
            }

            if (matches) {
                displayedProducts.add(product);
            }
        }

        adapter.notifyDataSetChanged();

        if (displayedProducts.isEmpty()) {
            Toast.makeText(
                    this,
                    "Товары не найдены",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}
