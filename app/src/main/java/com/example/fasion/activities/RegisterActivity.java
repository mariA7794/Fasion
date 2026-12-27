package com.example.fasion.activities;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.fasion.R;
import com.example.fasion.database.DatabaseHelper;

import java.security.MessageDigest;

public class RegisterActivity extends AppCompatActivity {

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
        setContentView(R.layout.activity_register);

        EditText name = findViewById(R.id.registerName);
        EditText email = findViewById(R.id.registerEmail);
        EditText password = findViewById(R.id.registerPassword);
        EditText confirmPassword = findViewById(R.id.registerConfirmPassword);

        Button registerButton = findViewById(R.id.registerButton);
        TextView backToLogin = findViewById(R.id.backToLogin);

        registerButton.setOnClickListener(v -> {
            String userName = name.getText().toString().trim();
            String userEmail = email.getText().toString().trim();
            String userPassword = password.getText().toString();
            String confirm = confirmPassword.getText().toString();

            if (userName.isEmpty() || userEmail.isEmpty()
                    || userPassword.isEmpty() || confirm.isEmpty()) {
                Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(userEmail).matches()) {
                Toast.makeText(this, "Введите корректную почту", Toast.LENGTH_SHORT).show();
                return;
            }

            if (userPassword.length() < 8) {
                Toast.makeText(this, "Пароль должен содержать минимум 8 символов",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (!userPassword.equals(confirm)) {
                Toast.makeText(this, "Пароли не совпадают", Toast.LENGTH_SHORT).show();
                return;
            }

            DatabaseHelper helper = new DatabaseHelper(this);
            SQLiteDatabase db = helper.getWritableDatabase();

            Cursor cursor = db.query(
                    "Users",
                    new String[]{"user_id"},
                    "login = ?",
                    new String[]{userEmail},
                    null, null, null
            );

            boolean emailExists = cursor.moveToFirst();
            cursor.close();

            if (emailExists) {
                db.close();
                Toast.makeText(this, "Такая почта уже зарегистрирована",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            String passwordHash = hashPassword(userPassword);

            if (passwordHash == null) {
                db.close();
                Toast.makeText(this, "Ошибка обработки пароля",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            ContentValues values = new ContentValues();
            values.put("name", userName);
            values.put("login", userEmail);
            values.put("password_hash", passwordHash);
            values.put("role", "user");

            long result = db.insert("Users", null, values);
            db.close();

            if (result != -1) {
                Toast.makeText(this, "Регистрация успешна!",
                        Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Не удалось зарегистрироваться",
                        Toast.LENGTH_SHORT).show();
            }
        });

        backToLogin.setOnClickListener(v -> finish());
    }
}