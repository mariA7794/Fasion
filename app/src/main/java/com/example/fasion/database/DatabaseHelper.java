
package com.example.fasion.database;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "FashionStore.db";
    private static final int DATABASE_VERSION = 4;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE Users (" +
                "user_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "login TEXT UNIQUE NOT NULL," +
                "password_hash TEXT NOT NULL," +
                "role TEXT DEFAULT 'user')");

        db.execSQL("CREATE TABLE Categories (" +
                "category_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL)");

        db.execSQL("CREATE TABLE Products (" +
                "product_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "category_id INTEGER," +
                "name TEXT NOT NULL," +
                "description TEXT," +
                "price REAL NOT NULL," +
                "image TEXT," +
                "size TEXT," +
                "color TEXT," +
                "brand TEXT," +
                "specifications TEXT," +
                "FOREIGN KEY(category_id) REFERENCES Categories(category_id))");

        db.execSQL("CREATE TABLE Cart (" +
                "cart_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER," +
                "FOREIGN KEY(user_id) REFERENCES Users(user_id))");

        db.execSQL("CREATE TABLE CartItems (" +
                "cart_item_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "cart_id INTEGER," +
                "product_id INTEGER," +
                "quantity INTEGER DEFAULT 1," +
                "size TEXT," +
                "FOREIGN KEY(cart_id) REFERENCES Cart(cart_id)," +
                "FOREIGN KEY(product_id) REFERENCES Products(product_id))");

        db.execSQL("CREATE TABLE Orders (" +
                "order_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER," +
                "order_date TEXT," +
                "total_price REAL," +
                "status TEXT," +
                "delivery_address TEXT," +
                "FOREIGN KEY(user_id) REFERENCES Users(user_id))");

        db.execSQL("CREATE TABLE OrderItems (" +
                "order_item_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "order_id INTEGER," +
                "product_id INTEGER," +
                "quantity INTEGER," +
                "price REAL," +
                "size TEXT," +
                "FOREIGN KEY(order_id) REFERENCES Orders(order_id)," +
                "FOREIGN KEY(product_id) REFERENCES Products(product_id))");

        createReviewsTable(db);
        createFavoritesTable(db);
        insertCategories(db);
    }

    private void insertCategories(SQLiteDatabase db) {

        String[] categories = {
                "Одежда",
                "Обувь",
                "Аксессуары",
                "Косметика",
                "Уход за кожей",
                "Уход за волосами",
                "Парфюмерия",
                "Украшения",
                "Дом и интерьер",
                "Электроника",
                "Сумки",
                "Спорт",
                "Товары для животных",
                "Канцелярия",
                "Подарки"
        };

        for (String category : categories) {

            Cursor cursor = db.rawQuery(
                    "SELECT category_id FROM Categories WHERE name = ?",
                    new String[]{category}
            );

            boolean exists = cursor.moveToFirst();
            cursor.close();

            if (!exists) {
                db.execSQL(
                        "INSERT INTO Categories (name) VALUES (?)",
                        new Object[]{category}
                );
            }
        }
    }

    private void createReviewsTable(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE IF NOT EXISTS Reviews (" +
                "review_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "order_item_id INTEGER NOT NULL UNIQUE," +
                "user_id INTEGER NOT NULL," +
                "product_id INTEGER NOT NULL," +
                "rating INTEGER NOT NULL CHECK(rating >= 1 AND rating <= 5)," +
                "review_text TEXT," +
                "review_date TEXT," +
                "FOREIGN KEY(order_item_id) REFERENCES OrderItems(order_item_id)," +
                "FOREIGN KEY(user_id) REFERENCES Users(user_id)," +
                "FOREIGN KEY(product_id) REFERENCES Products(product_id))");
    }

    private void createFavoritesTable(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE IF NOT EXISTS Favorites (" +
                "favorite_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER NOT NULL," +
                "product_id INTEGER NOT NULL," +
                "FOREIGN KEY(user_id) REFERENCES Users(user_id)," +
                "FOREIGN KEY(product_id) REFERENCES Products(product_id)," +
                "UNIQUE(user_id, product_id))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        if (oldVersion < 2) {
            createReviewsTable(db);
        }

        if (oldVersion < 3) {

            db.execSQL("ALTER TABLE Products ADD COLUMN brand TEXT");
            db.execSQL("ALTER TABLE Products ADD COLUMN specifications TEXT");

            insertCategories(db);
        }

        if (oldVersion < 4) {
            createFavoritesTable(db);
        }
    }
}
