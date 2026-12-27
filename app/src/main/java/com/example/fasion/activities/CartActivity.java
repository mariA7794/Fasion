package com.example.fasion.activities;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fasion.R;
import com.example.fasion.adapters.CartAdapter;
import com.example.fasion.database.DatabaseHelper;
import com.example.fasion.models.CartItem;

import java.util.ArrayList;
import java.util.List;

public class CartActivity extends AppCompatActivity {

    private RecyclerView cartRecyclerView;
    private TextView emptyCartText;
    private TextView cartTotal;

    private List<CartItem> cartItems;
    private CartAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        cartRecyclerView = findViewById(R.id.cartRecyclerView);
        emptyCartText = findViewById(R.id.emptyCartText);
        cartTotal = findViewById(R.id.cartTotal);

        Button checkoutButton = findViewById(R.id.checkoutButton);
        Button historyButton = findViewById(R.id.orderHistoryButton);

        cartRecyclerView.setLayoutManager(
                new LinearLayoutManager(this)
        );

        cartItems = new ArrayList<>();

        adapter = new CartAdapter(cartItems, this::loadCart);
        cartRecyclerView.setAdapter(adapter);

        loadCart();

        checkoutButton.setOnClickListener(v -> {

            if (cartItems.isEmpty()) {
                Toast.makeText(this,
                        "Корзина пуста",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            int userId = getSharedPreferences("UserData", MODE_PRIVATE)
                    .getInt("user_id", -1);

            if (userId == -1) {
                Toast.makeText(this,
                        "Для оформления заказа войдите в аккаунт",
                        Toast.LENGTH_LONG).show();

                startActivity(new Intent(
                        CartActivity.this,
                        LoginActivity.class
                ));

                return;
            }

            startActivity(new Intent(
                    CartActivity.this,
                    OrderActivity.class
            ));
        });

        historyButton.setOnClickListener(v -> {

            int userId = getSharedPreferences("UserData", MODE_PRIVATE)
                    .getInt("user_id", -1);

            if (userId == -1) {
                Toast.makeText(this,
                        "Войдите в аккаунт, чтобы посмотреть заказы",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            startActivity(new Intent(
                    CartActivity.this,
                    OrderHistoryActivity.class
            ));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (adapter != null) {
            loadCart();
        }
    }

    private void loadCart() {

        cartItems.clear();

        int userId = getSharedPreferences("UserData", MODE_PRIVATE)
                .getInt("user_id", -1);

        DatabaseHelper helper = new DatabaseHelper(this);
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor;

        if (userId == -1) {

            cursor = db.rawQuery(
                    "SELECT CartItems.cart_item_id, Products.product_id, " +
                            "Products.name, Products.price, CartItems.quantity " +
                            "FROM Cart " +
                            "INNER JOIN CartItems ON Cart.cart_id = CartItems.cart_id " +
                            "INNER JOIN Products ON CartItems.product_id = Products.product_id " +
                            "WHERE Cart.user_id IS NULL",
                    null
            );

        } else {

            cursor = db.rawQuery(
                    "SELECT CartItems.cart_item_id, Products.product_id, " +
                            "Products.name, Products.price, CartItems.quantity " +
                            "FROM Cart " +
                            "INNER JOIN CartItems ON Cart.cart_id = CartItems.cart_id " +
                            "INNER JOIN Products ON CartItems.product_id = Products.product_id " +
                            "WHERE Cart.user_id = ?",
                    new String[]{String.valueOf(userId)}
            );
        }

        double total = 0;

        while (cursor.moveToNext()) {

            int cartItemId = cursor.getInt(0);
            int productId = cursor.getInt(1);
            String name = cursor.getString(2);
            double price = cursor.getDouble(3);
            int quantity = cursor.getInt(4);

            cartItems.add(new CartItem(
                    cartItemId,
                    productId,
                    name,
                    price,
                    quantity,
                    0
            ));

            total += price * quantity;
        }

        cursor.close();
        db.close();

        adapter.notifyDataSetChanged();

        boolean isEmpty = cartItems.isEmpty();

        emptyCartText.setVisibility(
                isEmpty ? View.VISIBLE : View.GONE
        );

        cartRecyclerView.setVisibility(
                isEmpty ? View.GONE : View.VISIBLE
        );

        cartTotal.setText(
                "Итого: " + total + " ₽"
        );
    }
}
