package com.example.fasion.activities;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.fasion.R;
import com.example.fasion.database.DatabaseHelper;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class OrderHistoryActivity extends AppCompatActivity {

    private LinearLayout ordersContainer;
    private final Locale russian = new Locale("ru", "RU");
    private int userId;

    private final int brown = Color.rgb(73, 55, 47);
    private final int green = Color.rgb(40, 130, 85);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_history);

        ordersContainer = findViewById(R.id.ordersContainer);

        userId = getSharedPreferences(
                "UserData", MODE_PRIVATE
        ).getInt("user_id", -1);

        loadOrders();
    }

    private TextView createText(String value, int size, int color) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        return text;
    }

    private GradientDrawable createBackground(int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(22);
        return drawable;
    }

    private Date getDeliveryDate(String address) {
        if (address == null) return null;

        String marker = "Дата доставки:";
        int position = address.indexOf(marker);

        if (position == -1) return null;

        String dateText = address.substring(
                position + marker.length()
        ).trim();

        try {
            SimpleDateFormat format =
                    new SimpleDateFormat("d MMMM yyyy", russian);

            format.setLenient(false);
            return format.parse(dateText);

        } catch (Exception e) {
            return null;
        }
    }

    private boolean isDelivered(Date deliveryDate) {
        if (deliveryDate == null) return false;

        Calendar delivery = Calendar.getInstance();
        delivery.setTime(deliveryDate);

        delivery.set(Calendar.HOUR_OF_DAY, 0);
        delivery.set(Calendar.MINUTE, 0);
        delivery.set(Calendar.SECOND, 0);
        delivery.set(Calendar.MILLISECOND, 0);

        Calendar today = Calendar.getInstance();

        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);

        return !delivery.after(today);
    }

    private String formatDeliveryDate(Date date) {
        SimpleDateFormat format =
                new SimpleDateFormat("d MMMM", russian);

        return "Доставлен " + format.format(date);
    }

    private void addReviewSection(
            LinearLayout card,
            int orderItemId,
            int productId
    ) {

        LinearLayout reviewLayout = new LinearLayout(this);
        reviewLayout.setOrientation(LinearLayout.VERTICAL);
        reviewLayout.setPadding(0, 12, 0, 12);

        TextView heading = createText(
                "Оцените товар",
                16,
                brown
        );

        heading.setTypeface(null, Typeface.BOLD);
        reviewLayout.addView(heading);

        RatingBar ratingBar = new RatingBar(this);
        ratingBar.setNumStars(5);
        ratingBar.setStepSize(1);
        ratingBar.setRating(0);
        ratingBar.setIsIndicator(false);

        reviewLayout.addView(ratingBar);

        EditText reviewInput = new EditText(this);
        reviewInput.setHint("Напишите свой отзыв...");
        reviewInput.setTextSize(14);
        reviewInput.setMinLines(2);
        reviewInput.setMaxLines(4);
        reviewInput.setGravity(Gravity.TOP);
        reviewInput.setPadding(12, 10, 12, 10);
        reviewInput.setBackground(createBackground(
                Color.rgb(248, 245, 240)
        ));

        LinearLayout.LayoutParams inputParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        inputParams.topMargin = 8;
        reviewLayout.addView(reviewInput, inputParams);

        DatabaseHelper helper = new DatabaseHelper(this);
        SQLiteDatabase readDb = helper.getReadableDatabase();

        Cursor reviewCursor = readDb.rawQuery(
                "SELECT rating, review_text FROM Reviews " +
                        "WHERE order_item_id = ? AND user_id = ?",
                new String[]{
                        String.valueOf(orderItemId),
                        String.valueOf(userId)
                }
        );

        boolean hasExistingReview = false;

        if (reviewCursor.moveToFirst()) {
            hasExistingReview = true;
            ratingBar.setRating(reviewCursor.getFloat(0));
            reviewInput.setText(reviewCursor.getString(1));
        }

        reviewCursor.close();
        readDb.close();

        Button saveButton = new Button(this);

        saveButton.setText(hasExistingReview
                ? "Обновить отзыв"
                : "Сохранить отзыв");

        saveButton.setTextColor(Color.WHITE);
        saveButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(brown)
        );

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        buttonParams.topMargin = 8;
        reviewLayout.addView(saveButton, buttonParams);

        saveButton.setOnClickListener(v -> {

            int rating = Math.round(ratingBar.getRating());

            String reviewText =
                    reviewInput.getText().toString().trim();

            if (rating < 1 || rating > 5) {
                Toast.makeText(
                        this,
                        "Выберите оценку",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            if (reviewText.isEmpty()) {
                Toast.makeText(
                        this,
                        "Напишите отзыв",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            DatabaseHelper saveHelper = new DatabaseHelper(this);
            SQLiteDatabase db = saveHelper.getWritableDatabase();

            try {
                ContentValues values = new ContentValues();

                values.put("order_item_id", orderItemId);
                values.put("user_id", userId);
                values.put("product_id", productId);
                values.put("rating", rating);
                values.put("review_text", reviewText);

                String reviewDate = new SimpleDateFormat(
                        "dd.MM.yyyy",
                        Locale.getDefault()
                ).format(new Date());

                values.put("review_date", reviewDate);

                int updated = db.update(
                        "Reviews",
                        values,
                        "order_item_id = ? AND user_id = ?",
                        new String[]{
                                String.valueOf(orderItemId),
                                String.valueOf(userId)
                        }
                );

                if (updated == 0) {
                    db.insertOrThrow(
                            "Reviews",
                            null,
                            values
                    );
                }

                Toast.makeText(
                        this,
                        "Отзыв сохранён!",
                        Toast.LENGTH_SHORT
                ).show();

                saveButton.setText("Обновить отзыв");

            } catch (Exception e) {
                Toast.makeText(
                        this,
                        "Ошибка сохранения отзыва",
                        Toast.LENGTH_SHORT
                ).show();

            } finally {
                db.close();
            }
        });

        card.addView(reviewLayout);
    }

    private void loadOrders() {

        if (userId == -1) {
            ordersContainer.addView(createText(
                    "Войдите в аккаунт, чтобы посмотреть покупки",
                    16,
                    Color.GRAY
            ));
            return;
        }

        DatabaseHelper helper = new DatabaseHelper(this);
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor orders = db.rawQuery(
                "SELECT order_id, order_date, total_price, " +
                        "delivery_address, status " +
                        "FROM Orders WHERE user_id = ? ORDER BY order_id DESC",
                new String[]{String.valueOf(userId)}
        );

        int displayedOrders = 0;

        while (orders.moveToNext()) {

            int orderId = orders.getInt(0);
            String orderDate = orders.getString(1);
            double total = orders.getDouble(2);
            String address = orders.getString(3);
            String status = orders.getString(4);

            Date deliveryDate = getDeliveryDate(address);

            boolean manuallyDelivered =
                    status != null &&
                            status.trim().equalsIgnoreCase("Доставлен");

            boolean dateDelivered = isDelivered(deliveryDate);

            if (!manuallyDelivered && !dateDelivered) {
                continue;
            }

            displayedOrders++;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(16, 16, 16, 16);
            card.setBackground(createBackground(Color.WHITE));

            LinearLayout.LayoutParams cardParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            cardParams.bottomMargin = 18;
            ordersContainer.addView(card, cardParams);

            TextView title = createText(
                    "Заказ №" + orderId,
                    20,
                    brown
            );

            title.setTypeface(null, Typeface.BOLD);
            card.addView(title);

            card.addView(createText(
                    "Оформлен: " + orderDate,
                    13,
                    Color.GRAY
            ));

            TextView delivered = createText(
                    deliveryDate != null
                            ? formatDeliveryDate(deliveryDate)
                            : "Получение подтверждено",
                    15,
                    green
            );

            delivered.setTypeface(null, Typeface.BOLD);
            delivered.setPadding(0, 10, 0, 10);
            card.addView(delivered);

            Cursor items = db.rawQuery(
                    "SELECT OrderItems.order_item_id, " +
                            "Products.product_id, Products.name, Products.image, " +
                            "OrderItems.quantity, OrderItems.price, OrderItems.size " +
                            "FROM OrderItems INNER JOIN Products " +
                            "ON OrderItems.product_id = Products.product_id " +
                            "WHERE OrderItems.order_id = ?",
                    new String[]{String.valueOf(orderId)}
            );

            while (items.moveToNext()) {

                int orderItemId = items.getInt(0);
                int productId = items.getInt(1);

                String name = items.getString(2);
                String imageName = items.getString(3);

                int quantity = items.getInt(4);
                double price = items.getDouble(5);
                String size = items.getString(6);

                LinearLayout product = new LinearLayout(this);
                product.setOrientation(LinearLayout.VERTICAL);
                product.setPadding(0, 10, 0, 10);

                LinearLayout productInfo = new LinearLayout(this);
                productInfo.setOrientation(LinearLayout.HORIZONTAL);
                productInfo.setGravity(Gravity.CENTER_VERTICAL);

                ImageView image = new ImageView(this);
                image.setScaleType(ImageView.ScaleType.CENTER_CROP);

                int imageId = 0;

                if (imageName != null && !imageName.isEmpty()) {
                    imageId = getResources().getIdentifier(
                            imageName,
                            "drawable",
                            getPackageName()
                    );
                }

                if (imageId != 0) {
                    image.setImageResource(imageId);
                } else {
                    image.setImageResource(
                            android.R.drawable.ic_menu_gallery
                    );
                }

                productInfo.addView(
                        image,
                        new LinearLayout.LayoutParams(100, 110)
                );

                LinearLayout info = new LinearLayout(this);
                info.setOrientation(LinearLayout.VERTICAL);
                info.setPadding(14, 0, 0, 0);

                TextView productName = createText(
                        name,
                        16,
                        brown
                );

                productName.setTypeface(null, Typeface.BOLD);
                info.addView(productName);

                info.addView(createText(
                        "Размер: " +
                                (size == null || size.isEmpty()
                                        ? "Не указан" : size),
                        14,
                        Color.GRAY
                ));

                info.addView(createText(
                        "Количество: " + quantity,
                        14,
                        Color.GRAY
                ));

                info.addView(createText(
                        String.format(
                                Locale.getDefault(),
                                "%.0f ₽",
                                price * quantity
                        ),
                        16,
                        brown
                ));

                productInfo.addView(
                        info,
                        new LinearLayout.LayoutParams(
                                0,
                                LinearLayout.LayoutParams.WRAP_CONTENT,
                                1
                        )
                );

                product.addView(productInfo);

                addReviewSection(
                        product,
                        orderItemId,
                        productId
                );

                card.addView(product);
            }

            items.close();

            TextView totalText = createText(
                    String.format(
                            Locale.getDefault(),
                            "Итого: %.0f ₽",
                            total
                    ),
                    19,
                    brown
            );

            totalText.setTypeface(null, Typeface.BOLD);
            totalText.setPadding(0, 10, 0, 10);
            card.addView(totalText);

            TextView statusText = createText(
                    "Покупка получена",
                    14,
                    green
            );

            card.addView(statusText);
        }

        orders.close();
        db.close();

        if (displayedOrders == 0) {
            TextView empty = createText(
                    "Пока нет полученных заказов",
                    16,
                    Color.GRAY
            );

            empty.setPadding(0, 20, 0, 0);
            ordersContainer.addView(empty);
        }
    }
}
