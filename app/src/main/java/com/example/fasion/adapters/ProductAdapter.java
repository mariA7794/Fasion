
package com.example.fasion.adapters;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fasion.R;
import com.example.fasion.activities.ProductDetailsActivity;
import com.example.fasion.database.DatabaseHelper;
import com.example.fasion.models.Product;

import java.util.List;
import java.util.Locale;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    private final List<Product> products;
    private final Runnable onFavoriteRemoved;

    public ProductAdapter(List<Product> products) {
        this(products, null);
    }

    public ProductAdapter(List<Product> products, Runnable onFavoriteRemoved) {
        this.products = products;
        this.onFavoriteRemoved = onFavoriteRemoved;
    }

    public static class ProductViewHolder extends RecyclerView.ViewHolder {

        ImageView productImage;
        TextView productName;
        TextView productPrice;
        Button addToCartButton;
        ImageButton favoriteButton;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);

            productImage = itemView.findViewById(R.id.productImage);
            productName = itemView.findViewById(R.id.productName);
            productPrice = itemView.findViewById(R.id.productPrice);
            addToCartButton = itemView.findViewById(R.id.addToCartButton);
            favoriteButton = itemView.findViewById(R.id.favoriteButton);
        }
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false);

        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ProductViewHolder holder,
            int position
    ) {
        Product product = products.get(position);

        holder.productName.setText(product.getName());

        holder.productPrice.setText(
                String.format(
                        Locale.getDefault(),
                        "%,.0f ₽",
                        product.getPrice()
                )
        );

        // ФОТОГРАФИИ ТОВАРОВ

        int imageResource;

        switch (product.getName()) {

            case "Базовая футболка":
                imageResource = R.drawable.tshirt_front;
                break;

            case "Женский свитер":
                imageResource = R.drawable.sweater_front;
                break;

            case "Классические брюки":
                imageResource = R.drawable.trousers_front;
                break;

            case "Сумка":
                imageResource = R.drawable.bag_front;
                break;

            case "AXIS-Y Dark Spot Correcting Glow Serum":
                imageResource = R.drawable.serum;
                break;

            case "Round Lab 1025 Dokdo Cleanser":
                imageResource = R.drawable.face_foam;
                break;

            case "INFLUENCE Hydra Foundation":
                imageResource = R.drawable.foundation;
                break;

            case "KIKO Milano Lip Gloss":
                imageResource = R.drawable.lip_gloss;
                break;

            case "Maybelline Lash Sensational Sky High":
                imageResource = R.drawable.mascara;
                break;

            case "MIXIT Stop Acne Face Serum":
                imageResource = R.drawable.face_cream;
                break;

            default:
                imageResource = R.drawable.product_placeholder;
                break;
        }

        holder.productImage.setImageResource(imageResource);

        // ОТКРЫТИЕ КАРТОЧКИ ТОВАРА

        View.OnClickListener openDetails = v -> {

            Intent intent = new Intent(
                    v.getContext(),
                    ProductDetailsActivity.class
            );

            intent.putExtra("productName", product.getName());
            intent.putExtra("productDescription", product.getDescription());
            intent.putExtra("productPrice", product.getPrice());
            intent.putExtra("productImage", imageResource);

            v.getContext().startActivity(intent);
        };

        holder.productImage.setOnClickListener(openDetails);
        holder.productName.setOnClickListener(openDetails);

        // ПОЛУЧАЕМ ID ПОЛЬЗОВАТЕЛЯ

        Context context = holder.itemView.getContext();

        int userId = context
                .getSharedPreferences("UserData", Context.MODE_PRIVATE)
                .getInt("user_id", -1);

        // ПРОВЕРЯЕМ ИЗБРАННОЕ

        DatabaseHelper databaseHelper = new DatabaseHelper(context);
        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        boolean isFavorite = false;
        int productId = -1;

        Cursor productCursor = null;
        Cursor favoriteCursor = null;

        try {

            productCursor = db.query(
                    "Products",
                    new String[]{"product_id"},
                    "name = ?",
                    new String[]{product.getName()},
                    null,
                    null,
                    null
            );

            if (productCursor.moveToFirst()) {

                productId = productCursor.getInt(0);

                if (userId != -1) {

                    favoriteCursor = db.query(
                            "Favorites",
                            new String[]{"favorite_id"},
                            "user_id = ? AND product_id = ?",
                            new String[]{
                                    String.valueOf(userId),
                                    String.valueOf(productId)
                            },
                            null,
                            null,
                            null
                    );

                    isFavorite = favoriteCursor.moveToFirst();
                }
            }

        } finally {

            if (productCursor != null) productCursor.close();
            if (favoriteCursor != null) favoriteCursor.close();
            db.close();
        }

        holder.favoriteButton.setImageResource(
                isFavorite
                        ? R.drawable.ic_favorite
                        : R.drawable.ic_favorite_border
        );

        // ДОБАВЛЕНИЕ И УДАЛЕНИЕ ИЗ ИЗБРАННОГО

        holder.favoriteButton.setOnClickListener(v -> {

            int currentUserId = context
                    .getSharedPreferences("UserData", Context.MODE_PRIVATE)
                    .getInt("user_id", -1);

            if (currentUserId == -1) {
                Toast.makeText(
                        context,
                        "Войдите в аккаунт, чтобы сохранять избранное",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            DatabaseHelper helper = new DatabaseHelper(context);
            SQLiteDatabase favoriteDb = helper.getWritableDatabase();

            Cursor pCursor = null;
            Cursor fCursor = null;

            try {

                int currentProductId = -1;

                pCursor = favoriteDb.query(
                        "Products",
                        new String[]{"product_id"},
                        "name = ?",
                        new String[]{product.getName()},
                        null,
                        null,
                        null
                );

                if (pCursor.moveToFirst()) {

                    currentProductId = pCursor.getInt(0);

                } else {

                    int categoryId = -1;

                    Cursor categoryCursor = favoriteDb.query(
                            "Categories",
                            new String[]{"category_id"},
                            "name = ?",
                            new String[]{product.getCategory()},
                            null,
                            null,
                            null
                    );

                    if (categoryCursor.moveToFirst()) {
                        categoryId = categoryCursor.getInt(0);
                    }

                    categoryCursor.close();

                    ContentValues productValues = new ContentValues();

                    if (categoryId != -1) {
                        productValues.put("category_id", categoryId);
                    }

                    productValues.put("name", product.getName());
                    productValues.put("description", product.getDescription());
                    productValues.put("price", product.getPrice());
                    productValues.put("image", imageResource);
                    productValues.put("size", product.getSize());
                    productValues.put("color", product.getColor());

                    currentProductId = (int) favoriteDb.insert(
                            "Products",
                            null,
                            productValues
                    );
                }

                if (currentProductId == -1) {
                    Toast.makeText(
                            context,
                            "Не удалось сохранить товар",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }

                fCursor = favoriteDb.query(
                        "Favorites",
                        new String[]{"favorite_id"},
                        "user_id = ? AND product_id = ?",
                        new String[]{
                                String.valueOf(currentUserId),
                                String.valueOf(currentProductId)
                        },
                        null,
                        null,
                        null
                );

                if (fCursor.moveToFirst()) {

                    favoriteDb.delete(
                            "Favorites",
                            "user_id = ? AND product_id = ?",
                            new String[]{
                                    String.valueOf(currentUserId),
                                    String.valueOf(currentProductId)
                            }
                    );

                    holder.favoriteButton.setImageResource(
                            R.drawable.ic_favorite_border
                    );

                    Toast.makeText(
                            context,
                            "Удалено из избранного",
                            Toast.LENGTH_SHORT
                    ).show();

                    // ОБНОВЛЯЕМ ЭКРАН ИЗБРАННОГО

                    if (onFavoriteRemoved != null) {
                        holder.itemView.post(onFavoriteRemoved);
                    }

                } else {

                    ContentValues values = new ContentValues();
                    values.put("user_id", currentUserId);
                    values.put("product_id", currentProductId);

                    long result = favoriteDb.insert("Favorites", null, values);

                    if (result != -1) {

                        holder.favoriteButton.setImageResource(
                                R.drawable.ic_favorite
                        );

                        Toast.makeText(
                                context,
                                "Добавлено в избранное",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }

            } catch (Exception e) {

                Toast.makeText(
                        context,
                        "Ошибка: " + e.getMessage(),
                        Toast.LENGTH_LONG
                ).show();

            } finally {

                if (pCursor != null) pCursor.close();
                if (fCursor != null) fCursor.close();
                favoriteDb.close();
            }
        });

        // ДОБАВЛЕНИЕ В КОРЗИНУ

        holder.addToCartButton.setOnClickListener(v -> {

            int currentUserId = context
                    .getSharedPreferences("UserData", Context.MODE_PRIVATE)
                    .getInt("user_id", -1);

            DatabaseHelper helper = new DatabaseHelper(context);
            SQLiteDatabase cartDb = helper.getWritableDatabase();

            Cursor categoryCursor = null;
            Cursor productCursor2 = null;
            Cursor cartCursor = null;
            Cursor cartItemCursor = null;

            try {

                int categoryId = -1;

                categoryCursor = cartDb.query(
                        "Categories",
                        new String[]{"category_id"},
                        "name = ?",
                        new String[]{product.getCategory()},
                        null,
                        null,
                        null
                );

                if (categoryCursor.moveToFirst()) {
                    categoryId = categoryCursor.getInt(0);
                }

                int cartProductId = -1;

                productCursor2 = cartDb.query(
                        "Products",
                        new String[]{"product_id"},
                        "name = ?",
                        new String[]{product.getName()},
                        null,
                        null,
                        null
                );

                if (productCursor2.moveToFirst()) {

                    cartProductId = productCursor2.getInt(0);

                    ContentValues updateValues = new ContentValues();
                    updateValues.put("image", imageResource);

                    cartDb.update(
                            "Products",
                            updateValues,
                            "product_id = ?",
                            new String[]{String.valueOf(cartProductId)}
                    );

                } else {

                    ContentValues productValues = new ContentValues();

                    if (categoryId != -1) {
                        productValues.put("category_id", categoryId);
                    }

                    productValues.put("name", product.getName());
                    productValues.put("description", product.getDescription());
                    productValues.put("price", product.getPrice());
                    productValues.put("image", imageResource);
                    productValues.put("size", product.getSize());
                    productValues.put("color", product.getColor());

                    cartProductId = (int) cartDb.insert(
                            "Products",
                            null,
                            productValues
                    );
                }

                if (cartProductId == -1) {
                    Toast.makeText(
                            context,
                            "Не удалось добавить товар",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }

                int cartId = -1;

                if (currentUserId != -1) {

                    cartCursor = cartDb.query(
                            "Cart",
                            new String[]{"cart_id"},
                            "user_id = ?",
                            new String[]{String.valueOf(currentUserId)},
                            null,
                            null,
                            null
                    );

                } else {

                    cartCursor = cartDb.query(
                            "Cart",
                            new String[]{"cart_id"},
                            "user_id IS NULL",
                            null,
                            null,
                            null,
                            null
                    );
                }

                if (cartCursor.moveToFirst()) {

                    cartId = cartCursor.getInt(0);

                } else {

                    ContentValues cartValues = new ContentValues();

                    if (currentUserId != -1) {
                        cartValues.put("user_id", currentUserId);
                    } else {
                        cartValues.putNull("user_id");
                    }

                    cartId = (int) cartDb.insert(
                            "Cart",
                            null,
                            cartValues
                    );
                }

                if (cartId == -1) {
                    Toast.makeText(
                            context,
                            "Не удалось открыть корзину",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }

                cartItemCursor = cartDb.query(
                        "CartItems",
                        new String[]{"quantity"},
                        "cart_id = ? AND product_id = ?",
                        new String[]{
                                String.valueOf(cartId),
                                String.valueOf(cartProductId)
                        },
                        null,
                        null,
                        null
                );

                if (cartItemCursor.moveToFirst()) {

                    int quantity = cartItemCursor.getInt(0);

                    ContentValues updateCartValues = new ContentValues();
                    updateCartValues.put("quantity", quantity + 1);

                    cartDb.update(
                            "CartItems",
                            updateCartValues,
                            "cart_id = ? AND product_id = ?",
                            new String[]{
                                    String.valueOf(cartId),
                                    String.valueOf(cartProductId)
                            }
                    );

                } else {

                    ContentValues cartItemValues = new ContentValues();

                    cartItemValues.put("cart_id", cartId);
                    cartItemValues.put("product_id", cartProductId);
                    cartItemValues.put("quantity", 1);
                    cartItemValues.put("size", product.getSize());

                    cartDb.insert(
                            "CartItems",
                            null,
                            cartItemValues
                    );
                }

                Toast.makeText(
                        context,
                        "Товар добавлен в корзину",
                        Toast.LENGTH_SHORT
                ).show();

            } catch (Exception e) {

                Toast.makeText(
                        context,
                        "Ошибка: " + e.getMessage(),
                        Toast.LENGTH_LONG
                ).show();

            } finally {

                if (categoryCursor != null) categoryCursor.close();
                if (productCursor2 != null) productCursor2.close();
                if (cartCursor != null) cartCursor.close();
                if (cartItemCursor != null) cartItemCursor.close();

                cartDb.close();
            }
        });
    }

    @Override
    public int getItemCount() {
        return products.size();
    }
}
