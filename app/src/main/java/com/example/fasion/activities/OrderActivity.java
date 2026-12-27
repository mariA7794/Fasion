package com.example.fasion.activities;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.fasion.R;
import com.example.fasion.database.DatabaseHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class OrderActivity extends AppCompatActivity {

    private EditText orderName;
    private EditText orderAddress;
    private TextView orderTotal;
    private TextView deliveryDate;
    private TextView deliveryAddressLabel;
    private LinearLayout orderProductsContainer;
    private RadioGroup deliveryGroup;
    private RadioGroup paymentGroup;

    private double total = 0;
    private double productsTotal = 0;
    private int userId;
    private int cartId = -1;

    private String expectedDeliveryDate;

    private final List<OrderProduct> products = new ArrayList<>();

    private static class OrderProduct {
        int productId;
        String name;
        String image;
        String size;
        int quantity;
        double price;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order);

        orderName = findViewById(R.id.orderName);
        orderAddress = findViewById(R.id.orderAddress);
        orderTotal = findViewById(R.id.orderTotal);
        deliveryDate = findViewById(R.id.deliveryDate);
        deliveryAddressLabel = findViewById(R.id.deliveryAddressLabel);
        orderProductsContainer = findViewById(R.id.orderProductsContainer);
        deliveryGroup = findViewById(R.id.deliveryGroup);
        paymentGroup = findViewById(R.id.paymentGroup);

        Button confirmButton = findViewById(R.id.confirmOrderButton);

        userId = getSharedPreferences("UserData", MODE_PRIVATE)
                .getInt("user_id", -1);

        if (userId == -1) {
            Toast.makeText(this, "Войдите в аккаунт",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        generateDeliveryDate();
        loadProducts();

        deliveryGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.pickupRadio) {
                deliveryAddressLabel.setText("Адрес пункта выдачи");
                orderAddress.setHint("Укажите адрес пункта выдачи");
            } else {
                deliveryAddressLabel.setText("Адрес курьерской доставки");
                orderAddress.setHint("Укажите улицу, дом и квартиру");
            }

            updateTotal();
        });

        confirmButton.setOnClickListener(v -> createOrder());
    }

    private void generateDeliveryDate() {

        Calendar calendar = Calendar.getInstance();

        int days = new Random().nextInt(5) + 3;

        calendar.add(Calendar.DAY_OF_MONTH, days);

        SimpleDateFormat format = new SimpleDateFormat(
                "d MMMM yyyy",
                new Locale("ru", "RU")
        );

        expectedDeliveryDate = format.format(calendar.getTime());

        deliveryDate.setText(
                "Ожидаемая дата доставки:\n" + expectedDeliveryDate
        );
    }

    private void loadProducts() {

        DatabaseHelper helper = new DatabaseHelper(this);
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cartCursor = null;
        Cursor cursor = null;

        try {

            cartCursor = db.query(
                    "Cart",
                    new String[]{"cart_id"},
                    "user_id = ?",
                    new String[]{String.valueOf(userId)},
                    null, null, null
            );

            if (!cartCursor.moveToFirst()) {
                Toast.makeText(this, "Корзина пуста",
                        Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            cartId = cartCursor.getInt(0);

            cursor = db.rawQuery(
                    "SELECT Products.product_id, Products.name, " +
                            "Products.price, Products.image, " +
                            "CartItems.quantity, CartItems.size " +
                            "FROM CartItems " +
                            "INNER JOIN Products ON " +
                            "CartItems.product_id = Products.product_id " +
                            "WHERE CartItems.cart_id = ?",
                    new String[]{String.valueOf(cartId)}
            );

            products.clear();
            productsTotal = 0;

            while (cursor.moveToNext()) {

                OrderProduct product = new OrderProduct();

                product.productId = cursor.getInt(0);
                product.name = cursor.getString(1);
                product.price = cursor.getDouble(2);
                product.image = cursor.getString(3);
                product.quantity = cursor.getInt(4);
                product.size = cursor.getString(5);

                products.add(product);

                productsTotal += product.price * product.quantity;
            }

        } finally {

            if (cursor != null) {
                cursor.close();
            }

            if (cartCursor != null) {
                cartCursor.close();
            }

            db.close();
        }

        if (products.isEmpty()) {
            Toast.makeText(this, "Корзина пуста",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        showProducts();
        updateTotal();
    }

    private void showProducts() {

        orderProductsContainer.removeAllViews();

        for (OrderProduct product : products) {

            LinearLayout row = new LinearLayout(this);

            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(5, 10, 5, 10);

            ImageView imageView = new ImageView(this);

            LinearLayout.LayoutParams imageParams =
                    new LinearLayout.LayoutParams(90, 100);

            imageParams.setMargins(0, 0, 15, 0);

            imageView.setLayoutParams(imageParams);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);

            int imageResource = getResources().getIdentifier(
                    product.image,
                    "drawable",
                    getPackageName()
            );

            if (imageResource != 0) {
                imageView.setImageResource(imageResource);
            } else {
                imageView.setImageResource(
                        android.R.drawable.ic_menu_gallery
                );
            }

            row.addView(imageView);

            LinearLayout info = new LinearLayout(this);

            info.setOrientation(LinearLayout.VERTICAL);

            TextView name = new TextView(this);
            name.setText(product.name);
            name.setTextSize(16);
            name.setTextColor(0xFF49372F);

            TextView details = new TextView(this);

            String sizeText = product.size == null
                    ? ""
                    : product.size;

            details.setText(
                    "Размер: " + sizeText +
                            "\nКоличество: " + product.quantity
            );

            details.setTextSize(13);
            details.setTextColor(0xFF88766C);

            TextView price = new TextView(this);

            price.setText(
                    product.price * product.quantity + " ₽"
            );

            price.setTextSize(15);
            price.setTextColor(0xFF49372F);
            price.setTypeface(null, android.graphics.Typeface.BOLD);

            info.addView(name);
            info.addView(details);
            info.addView(price);

            row.addView(info);

            orderProductsContainer.addView(row);
        }
    }

    private double getDeliveryPrice() {

        if (deliveryGroup.getCheckedRadioButtonId()
                == R.id.courierRadio) {
            return 299;
        }

        return 0;
    }

    private void updateTotal() {

        total = productsTotal + getDeliveryPrice();

        orderTotal.setText(
                "Товары: " + productsTotal + " ₽" +
                        "\nДоставка: " + getDeliveryPrice() + " ₽" +
                        "\nИтого: " + total + " ₽"
        );
    }

    private void createOrder() {

        String name = orderName.getText().toString().trim();
        String address = orderAddress.getText().toString().trim();

        if (name.isEmpty() || address.isEmpty()) {
            Toast.makeText(this, "Заполните все поля",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (products.isEmpty() || cartId == -1) {
            Toast.makeText(this, "Корзина пуста",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String deliveryMethod;

        if (deliveryGroup.getCheckedRadioButtonId()
                == R.id.courierRadio) {
            deliveryMethod = "Курьерская доставка";
        } else {
            deliveryMethod = "Пункт выдачи";
        }

        String paymentMethod;

        int paymentId = paymentGroup.getCheckedRadioButtonId();

        if (paymentId == R.id.cashRadio) {
            paymentMethod = "Оплата при получении";
        } else if (paymentId == R.id.sbpRadio) {
            paymentMethod = "СБП";
        } else {
            paymentMethod = "Банковская карта";
        }

        DatabaseHelper helper = new DatabaseHelper(this);
        SQLiteDatabase db = helper.getWritableDatabase();

        String date = new SimpleDateFormat(
                "dd.MM.yyyy HH:mm",
                Locale.getDefault()
        ).format(new Date());

        long orderId = -1;

        db.beginTransaction();

        try {

            ContentValues orderValues = new ContentValues();

            orderValues.put("user_id", userId);
            orderValues.put("order_date", date);
            orderValues.put("total_price", total);
            orderValues.put("status", "Новый");

            orderValues.put(
                    "delivery_address",
                    "Получатель: " + name +
                            ". Способ получения: " + deliveryMethod +
                            ". Адрес: " + address +
                            ". Оплата: " + paymentMethod +
                            ". Дата доставки: " + expectedDeliveryDate
            );

            orderId = db.insert("Orders", null, orderValues);

            if (orderId == -1) {
                throw new Exception("Ошибка создания заказа");
            }

            for (OrderProduct product : products) {

                ContentValues itemValues = new ContentValues();

                itemValues.put("order_id", orderId);
                itemValues.put("product_id", product.productId);
                itemValues.put("quantity", product.quantity);
                itemValues.put("price", product.price);
                itemValues.put("size", product.size);

                long result = db.insert(
                        "OrderItems",
                        null,
                        itemValues
                );

                if (result == -1) {
                    throw new Exception("Ошибка сохранения товара");
                }
            }

            db.delete(
                    "CartItems",
                    "cart_id = ?",
                    new String[]{String.valueOf(cartId)}
            );

            db.setTransactionSuccessful();

        } catch (Exception e) {

            orderId = -1;

        } finally {

            db.endTransaction();
            db.close();
        }

        if (orderId != -1) {

            Toast.makeText(
                    this,
                    "Заказ успешно оформлен!\nДоставка: " +
                            expectedDeliveryDate,
                    Toast.LENGTH_LONG
            ).show();

            finish();

        } else {

            Toast.makeText(
                    this,
                    "Не удалось оформить заказ",
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}
