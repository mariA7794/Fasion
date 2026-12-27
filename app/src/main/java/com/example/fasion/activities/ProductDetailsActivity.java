
package com.example.fasion.activities;

import android.os.Bundle;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fasion.R;
import com.example.fasion.ThemeManager;
import com.example.fasion.database.DatabaseHelper;

public class ProductDetailsActivity extends AppCompatActivity {

    private String productName;
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_product_details);

        databaseHelper = new DatabaseHelper(this);

        TextView name = findViewById(R.id.detailName);
        TextView price = findViewById(R.id.detailPrice);
        TextView description = findViewById(R.id.detailDescription);
        ImageView image = findViewById(R.id.detailImage);
        Spinner size = findViewById(R.id.detailSize);

        productName = getIntent().getStringExtra("productName");
        String productDescription = getIntent().getStringExtra("productDescription");
        double productPrice = getIntent().getDoubleExtra("productPrice", 0);
        int imageResource = getIntent().getIntExtra("productImage", 0);

        name.setText(productName != null ? productName : "Товар");
        price.setText(productPrice + " ₽");
        description.setText(productDescription != null
                ? productDescription
                : "Описание товара");

        if (imageResource != 0) {
            image.setImageResource(imageResource);
        }

        String[] sizes = {"XS", "S", "M", "L", "XL"};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                sizes
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        size.setAdapter(adapter);

        Button addToCart = findViewById(R.id.detailAddToCartButton);

        addToCart.setOnClickListener(v ->
                Toast.makeText(
                        this,
                        "Товар добавлен в корзину",
                        Toast.LENGTH_SHORT
                ).show()
        );

        Button reviews = findViewById(R.id.openReviewsButton);

        reviews.setOnClickListener(v -> showReviews());
    }

    private void showReviews() {

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        Cursor productCursor = null;
        Cursor reviewsCursor = null;

        try {

            productCursor = db.query(
                    "Products",
                    new String[]{"product_id"},
                    "name = ?",
                    new String[]{productName},
                    null,
                    null,
                    null
            );

            if (!productCursor.moveToFirst()) {
                showEmptyReviews();
                return;
            }

            int productId = productCursor.getInt(0);

            reviewsCursor = db.rawQuery(
                    "SELECT rating, review_text, review_date " +
                            "FROM Reviews WHERE product_id = ? " +
                            "ORDER BY review_id DESC",
                    new String[]{String.valueOf(productId)}
            );

            if (reviewsCursor.getCount() == 0) {
                showEmptyReviews();
                return;
            }

            int count = reviewsCursor.getCount();
            double totalRating = 0;

            LinearLayout container = new LinearLayout(this);
            container.setOrientation(LinearLayout.VERTICAL);
            container.setPadding(40, 20, 40, 20);

            int textColor = ContextCompat.getColor(
                    this,
                    R.color.store_text
            );

            int secondaryColor = ContextCompat.getColor(
                    this,
                    R.color.store_text_secondary
            );

            while (reviewsCursor.moveToNext()) {

                int rating = reviewsCursor.getInt(0);
                String reviewText = reviewsCursor.getString(1);
                String reviewDate = reviewsCursor.getString(2);

                totalRating += rating;

                TextView ratingText = new TextView(this);
                ratingText.setText(
                        "★".repeat(rating) + "☆".repeat(5 - rating)
                );
                ratingText.setTextSize(20);
                ratingText.setTextColor(
                        android.graphics.Color.rgb(190, 145, 70)
                );

                container.addView(ratingText);

                TextView text = new TextView(this);

                text.setText(
                        reviewText != null && !reviewText.isEmpty()
                                ? reviewText
                                : "Покупатель не оставил текстовый отзыв"
                );

                text.setTextSize(15);
                text.setTextColor(textColor);
                text.setPadding(0, 8, 0, 8);

                container.addView(text);

                TextView date = new TextView(this);
                date.setText(reviewDate != null ? reviewDate : "");
                date.setTextSize(12);
                date.setTextColor(secondaryColor);

                container.addView(date);

                View divider = new View(this);
                divider.setBackgroundColor(secondaryColor);

                LinearLayout.LayoutParams dividerParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                2
                        );

                dividerParams.setMargins(0, 20, 0, 20);

                container.addView(divider, dividerParams);
            }

            double average = totalRating / count;

            TextView header = new TextView(this);

            header.setText(
                    "★ " + String.format("%.1f", average) +
                            " из 5\nВсего отзывов: " + count
            );

            header.setTextSize(20);
            header.setTextColor(textColor);
            header.setPadding(0, 0, 0, 25);

            container.addView(header, 0);

            ScrollView scrollView = new ScrollView(this);
            scrollView.addView(container);

            new AlertDialog.Builder(this)
                    .setTitle("Отзывы — " + productName)
                    .setView(scrollView)
                    .setPositiveButton("Закрыть", null)
                    .show();

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Ошибка загрузки отзывов: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

        } finally {

            if (productCursor != null) {
                productCursor.close();
            }

            if (reviewsCursor != null) {
                reviewsCursor.close();
            }

            db.close();
        }
    }

    private void showEmptyReviews() {

        new AlertDialog.Builder(this)
                .setTitle("Отзывы — " + productName)
                .setMessage(
                        "Пока у этого товара нет отзывов.\n\n" +
                                "Будьте первым, кто поделится впечатлением!"
                )
                .setPositiveButton("Хорошо", null)
                .show();
    }
}
