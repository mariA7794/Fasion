
package com.example.fasion.activities;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fasion.R;
import com.example.fasion.adapters.ProductAdapter;
import com.example.fasion.database.DatabaseHelper;
import com.example.fasion.models.Product;

import java.util.ArrayList;
import java.util.List;

public class FavoritesActivity extends AppCompatActivity {

    private RecyclerView favoritesRecyclerView;
    private TextView emptyFavoritesText;
    private ProductAdapter adapter;
    private final List<Product> favoriteProducts = new ArrayList<>();

    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorites);

        favoritesRecyclerView = findViewById(R.id.favoritesRecyclerView);
        emptyFavoritesText = findViewById(R.id.emptyFavoritesText);

        Button backButton = findViewById(R.id.favoritesBackButton);
        backButton.setOnClickListener(v -> finish());

        databaseHelper = new DatabaseHelper(this);

        favoritesRecyclerView.setLayoutManager(
                new GridLayoutManager(this, 2)
        );

        adapter = new ProductAdapter(
                favoriteProducts,
                this::loadFavorites
        );

        favoritesRecyclerView.setAdapter(adapter);

        loadFavorites();
    }

    private void loadFavorites() {

        favoriteProducts.clear();

        int userId = getSharedPreferences(
                "UserData",
                MODE_PRIVATE
        ).getInt("user_id", -1);

        if (userId == -1) {
            updateEmptyState();
            return;
        }

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor cursor = null;

        try {

            String query =
                    "SELECT " +
                            "p.product_id, " +
                            "p.name, " +
                            "p.description, " +
                            "p.price, " +
                            "COALESCE(c.name, ''), " +
                            "COALESCE(p.size, ''), " +
                            "COALESCE(p.color, '') " +
                            "FROM Favorites f " +
                            "INNER JOIN Products p ON f.product_id = p.product_id " +
                            "LEFT JOIN Categories c ON p.category_id = c.category_id " +
                            "WHERE f.user_id = ? " +
                            "ORDER BY f.favorite_id DESC";

            cursor = db.rawQuery(
                    query,
                    new String[]{String.valueOf(userId)}
            );

            while (cursor.moveToNext()) {

                Product product = new Product(
                        cursor.getInt(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getDouble(3),
                        cursor.getString(4),
                        cursor.getString(5),
                        cursor.getString(6)
                );

                favoriteProducts.add(product);
            }

        } catch (Exception e) {

            e.printStackTrace();

        } finally {

            if (cursor != null) {
                cursor.close();
            }
        }

        updateEmptyState();
    }

    private void updateEmptyState() {

        if (favoriteProducts.isEmpty()) {

            favoritesRecyclerView.setVisibility(View.GONE);
            emptyFavoritesText.setVisibility(View.VISIBLE);

        } else {

            favoritesRecyclerView.setVisibility(View.VISIBLE);
            emptyFavoritesText.setVisibility(View.GONE);
        }

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (adapter != null) {
            loadFavorites();
        }
    }
}
