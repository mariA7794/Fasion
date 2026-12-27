package com.example.fasion.activities;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.fasion.MainActivity;
import com.example.fasion.R;
import com.example.fasion.database.DatabaseHelper;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

public class LoginActivity extends AppCompatActivity {

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes("UTF-8"));
            return Base64.encodeToString(hash, Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        EditText email = findViewById(R.id.loginEmail);
        EditText password = findViewById(R.id.loginPassword);

        Button loginButton = findViewById(R.id.loginButton);
        TextView goToRegister = findViewById(R.id.goToRegister);

        loginButton.setOnClickListener(v -> {

            String userEmail = email.getText().toString().trim();
            String userPassword = password.getText().toString();

            if (userEmail.isEmpty() || userPassword.isEmpty()) {
                Toast.makeText(this, "Заполните все поля",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            String passwordHash = hashPassword(userPassword);

            if (passwordHash == null) {
                Toast.makeText(this, "Ошибка обработки пароля",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            DatabaseHelper helper = new DatabaseHelper(this);
            SQLiteDatabase db = helper.getReadableDatabase();

            Cursor cursor = db.query(
                    "Users",
                    new String[]{"user_id"},
                    "login = ? AND password_hash = ?",
                    new String[]{userEmail, passwordHash},
                    null, null, null
            );

            int userId = -1;

            if (cursor.moveToFirst()) {
                userId = cursor.getInt(0);
            }

            cursor.close();
            db.close();

            if (userId != -1) {

                getSharedPreferences("UserData", MODE_PRIVATE)
                        .edit()
                        .putInt("user_id", userId)
                        .apply();

                boolean merged = mergeGuestCart(userId);

                Toast.makeText(this,
                        merged
                                ? "Вход выполнен!"
                                : "Вход выполнен, но корзину не удалось перенести",
                        Toast.LENGTH_LONG).show();

                Intent intent = new Intent(this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK);

                startActivity(intent);
                finish();

            } else {
                Toast.makeText(this, "Неверная почта или пароль",
                        Toast.LENGTH_SHORT).show();
            }
        });

        goToRegister.setOnClickListener(v -> {
            Intent intent = new Intent(this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    private boolean mergeGuestCart(int userId) {

        DatabaseHelper helper = new DatabaseHelper(this);
        SQLiteDatabase db = helper.getWritableDatabase();

        try {
            db.beginTransaction();

            int userCartId = -1;

            Cursor userCartCursor = db.query(
                    "Cart",
                    new String[]{"cart_id"},
                    "user_id = ?",
                    new String[]{String.valueOf(userId)},
                    null, null, null
            );

            if (userCartCursor.moveToFirst()) {
                userCartId = userCartCursor.getInt(0);
            }

            userCartCursor.close();

            if (userCartId == -1) {
                ContentValues cartValues = new ContentValues();
                cartValues.put("user_id", userId);

                userCartId = (int) db.insert(
                        "Cart", null, cartValues
                );
            }

            if (userCartId == -1) {
                return false;
            }

            List<Integer> guestCartIds = new ArrayList<>();

            Cursor guestCarts = db.query(
                    "Cart",
                    new String[]{"cart_id"},
                    "user_id IS NULL",
                    null, null, null, null
            );

            while (guestCarts.moveToNext()) {
                guestCartIds.add(guestCarts.getInt(0));
            }

            guestCarts.close();

            for (int guestCartId : guestCartIds) {

                List<ContentValues> guestItems = new ArrayList<>();

                Cursor itemsCursor = db.query(
                        "CartItems",
                        new String[]{"product_id", "quantity", "size"},
                        "cart_id = ?",
                        new String[]{String.valueOf(guestCartId)},
                        null, null, null
                );

                while (itemsCursor.moveToNext()) {

                    ContentValues item = new ContentValues();

                    item.put("product_id", itemsCursor.getInt(0));
                    item.put("quantity", itemsCursor.getInt(1));
                    item.put("size", itemsCursor.getString(2));

                    guestItems.add(item);
                }

                itemsCursor.close();

                for (ContentValues guestItem : guestItems) {

                    int productId = guestItem.getAsInteger("product_id");
                    int quantity = guestItem.getAsInteger("quantity");
                    String size = guestItem.getAsString("size");

                    Cursor existingItem = db.query(
                            "CartItems",
                            new String[]{"cart_item_id", "quantity"},
                            "cart_id = ? AND product_id = ? AND size IS ?",
                            new String[]{
                                    String.valueOf(userCartId),
                                    String.valueOf(productId),
                                    size
                            },
                            null, null, null
                    );

                    if (existingItem.moveToFirst()) {

                        int itemId = existingItem.getInt(0);
                        int oldQuantity = existingItem.getInt(1);

                        ContentValues updateValues = new ContentValues();
                        updateValues.put("quantity", oldQuantity + quantity);

                        db.update(
                                "CartItems",
                                updateValues,
                                "cart_item_id = ?",
                                new String[]{String.valueOf(itemId)}
                        );

                    } else {

                        ContentValues newItem = new ContentValues();
                        newItem.put("cart_id", userCartId);
                        newItem.put("product_id", productId);
                        newItem.put("quantity", quantity);
                        newItem.put("size", size);

                        db.insert("CartItems", null, newItem);
                    }

                    existingItem.close();
                }

                db.delete(
                        "CartItems",
                        "cart_id = ?",
                        new String[]{String.valueOf(guestCartId)}
                );

                db.delete(
                        "Cart",
                        "cart_id = ?",
                        new String[]{String.valueOf(guestCartId)}
                );
            }

            db.setTransactionSuccessful();
            return true;

        } catch (Exception e) {
            return false;

        } finally {
            if (db.inTransaction()) {
                db.endTransaction();
            }

            db.close();
        }
    }
}
