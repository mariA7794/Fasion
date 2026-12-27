
package com.example.fasion.activities;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.fasion.R;
import com.example.fasion.database.DatabaseHelper;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MyOrdersActivity extends AppCompatActivity {

    private LinearLayout myOrdersContainer;
    private final Locale russian = new Locale("ru", "RU");

    private final int brown = Color.rgb(73, 55, 47);
    private final int green = Color.rgb(112, 145, 105);
    private final int gray = Color.rgb(205, 195, 185);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_orders);

        myOrdersContainer = findViewById(R.id.myOrdersContainer);

        loadMyOrders();
    }

    private TextView createText(String text, int size, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0, 5, 0, 5);
        return view;
    }

    private GradientDrawable createBackground(int color) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(24);
        background.setStroke(1, Color.rgb(230, 222, 213));
        return background;
    }

    private Date getDeliveryDate(String address) {
        try {
            if (address == null) return null;

            String marker = "Дата доставки:";
            int position = address.indexOf(marker);

            if (position == -1) return null;

            String dateText = address.substring(
                    position + marker.length()
            ).trim();

            SimpleDateFormat format =
                    new SimpleDateFormat("d MMMM yyyy", russian);

            return format.parse(dateText);

        } catch (Exception e) {
            return null;
        }
    }

    private int getDaysUntilDelivery(Date date) {
        Calendar today = Calendar.getInstance();
        Calendar delivery = Calendar.getInstance();

        today.setTime(new Date());
        delivery.setTime(date);

        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);

        delivery.set(Calendar.HOUR_OF_DAY, 0);
        delivery.set(Calendar.MINUTE, 0);
        delivery.set(Calendar.SECOND, 0);
        delivery.set(Calendar.MILLISECOND, 0);

        long difference =
                delivery.getTimeInMillis() - today.getTimeInMillis();

        return (int) (difference / (24 * 60 * 60 * 1000));
    }

    private String getDeliveryLabel(Date date) {
        int days = getDaysUntilDelivery(date);

        if (days == 1) return "Завтра";
        if (days == 2) return "Послезавтра";
        if (days == 0) return "Сегодня";

        return new SimpleDateFormat("d MMMM", russian).format(date);
    }

    private int getCurrentStage(int days) {
        if (days <= 3) return 2;
        if (days <= 5) return 1;
        return 0;
    }

    private void addProgress(LinearLayout card, int currentStage) {

        String[] stages = {
                "Оформлен",
                "Собирается",
                "В пути",
                "Доставлен"
        };

        LinearLayout progress = new LinearLayout(this);
        progress.setOrientation(LinearLayout.HORIZONTAL);
        progress.setGravity(Gravity.CENTER);
        progress.setPadding(0, 18, 0, 12);

        for (int i = 0; i < stages.length; i++) {

            LinearLayout stageLayout = new LinearLayout(this);
            stageLayout.setOrientation(LinearLayout.VERTICAL);
            stageLayout.setGravity(Gravity.CENTER);

            stageLayout.setLayoutParams(
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1
                    )
            );

            TextView circle = createText(
                    i <= currentStage ? "✓" : "○",
                    17,
                    i <= currentStage ? Color.WHITE : gray
            );

            circle.setGravity(Gravity.CENTER);
            circle.setTypeface(null, Typeface.BOLD);
            circle.setBackground(createBackground(
                    i <= currentStage ? green : Color.rgb(245, 241, 236)
            ));

            LinearLayout.LayoutParams circleParams =
                    new LinearLayout.LayoutParams(32, 32);

            circleParams.gravity = Gravity.CENTER;
            circle.setLayoutParams(circleParams);

            TextView label = createText(
                    stages[i],
                    10,
                    i <= currentStage ? brown : Color.GRAY
            );

            label.setGravity(Gravity.CENTER);

            stageLayout.addView(circle);
            stageLayout.addView(label);

            progress.addView(stageLayout);
        }

        card.addView(progress);
    }

    private void confirmDelivery(int orderId) {

        DatabaseHelper helper = new DatabaseHelper(this);
        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("status", "Доставлен");

        int updated = db.update(
                "Orders",
                values,
                "order_id = ?",
                new String[]{String.valueOf(orderId)}
        );

        db.close();

        if (updated > 0) {
            Toast.makeText(
                    this,
                    "Заказ отмечен как доставленный",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            startActivity(getIntent());

        } else {
            Toast.makeText(
                    this,
                    "Не удалось обновить заказ",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void loadMyOrders() {

        int userId = getSharedPreferences(
                "UserData", MODE_PRIVATE
        ).getInt("user_id", -1);

        if (userId == -1) {
            showEmpty("Войдите в аккаунт, чтобы увидеть заказы");
            return;
        }

        DatabaseHelper helper = new DatabaseHelper(this);
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor orders = db.rawQuery(
                "SELECT order_id, order_date, total_price, delivery_address, status " +
                        "FROM Orders WHERE user_id = ? ORDER BY order_id DESC",
                new String[]{String.valueOf(userId)}
        );

        int displayedOrders = 0;

        if (orders.moveToFirst()) {
            do {

                int orderId = orders.getInt(0);
                String orderDate = orders.getString(1);
                double total = orders.getDouble(2);
                String address = orders.getString(3);
                String status = orders.getString(4);

                if ("Доставлен".equalsIgnoreCase(status)) {
                    continue;
                }

                Date deliveryDate = getDeliveryDate(address);

                if (deliveryDate == null) continue;

                int days = getDaysUntilDelivery(deliveryDate);

                if (days <= 0) continue;

                displayedOrders++;

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(18, 18, 18, 18);
                card.setBackground(createBackground(Color.WHITE));

                LinearLayout.LayoutParams cardParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                        );

                cardParams.bottomMargin = 20;
                card.setLayoutParams(cardParams);

                TextView title = createText(
                        "Заказ №" + orderId,
                        21,
                        brown
                );

                title.setTypeface(null, Typeface.BOLD);
                card.addView(title);

                card.addView(createText(
                        "Дата оформления: " + orderDate,
                        14,
                        Color.GRAY
                ));

                TextView delivery = createText(
                        "Ожидаемая доставка: " +
                                getDeliveryLabel(deliveryDate),
                        16,
                        brown
                );

                delivery.setTypeface(null, Typeface.BOLD);
                card.addView(delivery);

                card.addView(createText(
                        "Статус: " + getStageText(days),
                        14,
                        green
                ));

                addProgress(card, getCurrentStage(days));

                addDivider(card);

                Cursor items = db.rawQuery(
                        "SELECT Products.name, OrderItems.quantity, " +
                                "OrderItems.price, OrderItems.size, Products.image " +
                                "FROM OrderItems " +
                                "INNER JOIN Products ON " +
                                "OrderItems.product_id = Products.product_id " +
                                "WHERE OrderItems.order_id = ?",
                        new String[]{String.valueOf(orderId)}
                );

                while (items.moveToNext()) {

                    LinearLayout item = new LinearLayout(this);
                    item.setOrientation(LinearLayout.HORIZONTAL);
                    item.setGravity(Gravity.CENTER_VERTICAL);
                    item.setPadding(0, 12, 0, 12);

                    ImageView image = new ImageView(this);

                    LinearLayout.LayoutParams imageParams =
                            new LinearLayout.LayoutParams(95, 105);

                    image.setLayoutParams(imageParams);
                    image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    image.setBackground(createBackground(
                            Color.rgb(245, 241, 236)
                    ));

                    String imageName = items.getString(4);

                    if (imageName != null && !imageName.isEmpty()) {

                        int imageId = getResources().getIdentifier(
                                imageName,
                                "drawable",
                                getPackageName()
                        );

                        if (imageId != 0) {
                            image.setImageResource(imageId);
                        }
                    }

                    item.addView(image);

                    LinearLayout details = new LinearLayout(this);
                    details.setOrientation(LinearLayout.VERTICAL);
                    details.setPadding(12, 0, 0, 0);

                    details.addView(createText(
                            items.getString(0),
                            15,
                            brown
                    ));

                    details.addView(createText(
                            "Размер: " + items.getString(3),
                            13,
                            Color.GRAY
                    ));

                    details.addView(createText(
                            "Количество: " + items.getInt(1),
                            13,
                            Color.GRAY
                    ));

                    details.addView(createText(
                            items.getDouble(2) + " ₽",
                            15,
                            brown
                    ));

                    item.addView(details);
                    card.addView(item);
                }

                items.close();

                addDivider(card);

                TextView totalText = createText(
                        "Итого: " + total + " ₽",
                        19,
                        brown
                );

                totalText.setTypeface(null, Typeface.BOLD);
                totalText.setGravity(Gravity.END);

                card.addView(totalText);

                Button deliveredButton = new Button(this);
                deliveredButton.setText("Подтвердить получение");
                deliveredButton.setTextColor(Color.WHITE);
                deliveredButton.setBackgroundTintList(
                        android.content.res.ColorStateList.valueOf(brown)
                );

                LinearLayout.LayoutParams buttonParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                        );

                buttonParams.topMargin = 14;
                deliveredButton.setLayoutParams(buttonParams);

                deliveredButton.setOnClickListener(v ->
                        confirmDelivery(orderId)
                );

                card.addView(deliveredButton);

                myOrdersContainer.addView(card);

            } while (orders.moveToNext());
        }

        orders.close();
        db.close();

        if (displayedOrders == 0) {
            showEmpty("Пока нет заказов в пути");
        }
    }

    private String getStageText(int days) {
        if (days > 5) return "Заказ оформлен";
        if (days > 3) return "Заказ собирается";
        return "Заказ в пути";
    }

    private void addDivider(LinearLayout card) {
        View divider = new View(this);

        divider.setBackgroundColor(
                Color.rgb(235, 228, 220)
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        1
                );

        params.setMargins(0, 10, 0, 10);
        divider.setLayoutParams(params);

        card.addView(divider);
    }

    private void showEmpty(String message) {
        TextView empty = createText(
                message,
                16,
                brown
        );

        empty.setGravity(Gravity.CENTER);
        empty.setPadding(15, 40, 15, 40);

        myOrdersContainer.addView(empty);
    }
}
