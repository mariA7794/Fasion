
package com.example.fasion.adapters;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fasion.R;
import com.example.fasion.database.DatabaseHelper;
import com.example.fasion.models.CartItem;

import java.util.List;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.CartViewHolder> {

    private final List<CartItem> cartItems;
    private final Runnable onCartChanged;

    public CartAdapter(List<CartItem> cartItems, Runnable onCartChanged) {
        this.cartItems = cartItems;
        this.onCartChanged = onCartChanged;
    }

    @NonNull
    @Override
    public CartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_cart, parent, false);

        return new CartViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CartViewHolder holder, int position) {
        CartItem item = cartItems.get(position);

        holder.name.setText(item.getName());
        holder.price.setText(item.getPrice() + " ₽");
        holder.quantity.setText(String.valueOf(item.getQuantity()));

        if (item.getImageResource() != 0) {
            holder.image.setImageResource(item.getImageResource());
        }

        holder.increase.setOnClickListener(v -> {
            updateQuantity(holder, item, 1);
        });

        holder.decrease.setOnClickListener(v -> {
            if (item.getQuantity() > 1) {
                updateQuantity(holder, item, -1);
            } else {
                deleteItem(holder, item);
            }
        });

        holder.remove.setOnClickListener(v -> {
            deleteItem(holder, item);
        });
    }

    private void updateQuantity(CartViewHolder holder, CartItem item, int change) {
        DatabaseHelper helper = new DatabaseHelper(holder.itemView.getContext());
        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("quantity", item.getQuantity() + change);

        db.update("CartItems", values,
                "cart_item_id = ?",
                new String[]{String.valueOf(item.getCartItemId())});

        db.close();
        onCartChanged.run();
    }

    private void deleteItem(CartViewHolder holder, CartItem item) {
        DatabaseHelper helper = new DatabaseHelper(holder.itemView.getContext());
        SQLiteDatabase db = helper.getWritableDatabase();

        db.delete("CartItems",
                "cart_item_id = ?",
                new String[]{String.valueOf(item.getCartItemId())});

        db.close();
        onCartChanged.run();
    }

    @Override
    public int getItemCount() {
        return cartItems.size();
    }

    static class CartViewHolder extends RecyclerView.ViewHolder {

        ImageView image;
        TextView name;
        TextView price;
        TextView quantity;
        Button increase;
        Button decrease;
        TextView remove;

        public CartViewHolder(@NonNull View itemView) {
            super(itemView);

            image = itemView.findViewById(R.id.cartProductImage);
            name = itemView.findViewById(R.id.cartProductName);
            price = itemView.findViewById(R.id.cartProductPrice);
            quantity = itemView.findViewById(R.id.cartProductQuantity);
            increase = itemView.findViewById(R.id.increaseQuantity);
            decrease = itemView.findViewById(R.id.decreaseQuantity);
            remove = itemView.findViewById(R.id.removeCartItem);
        }
    }
}
