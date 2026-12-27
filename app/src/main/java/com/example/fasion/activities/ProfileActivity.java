
package com.example.fasion.activities;

import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Outline;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fasion.R;
import com.example.fasion.ThemeManager;
import com.example.fasion.database.DatabaseHelper;
import com.yalantis.ucrop.UCrop;

import java.io.File;

public class ProfileActivity extends AppCompatActivity {

    private TextView userName;
    private TextView userEmail;
    private ImageView profileAvatar;

    private int userId;

    private ActivityResultLauncher<String[]> avatarPicker;
    private ActivityResultLauncher<Intent> cropLauncher;

    private static final String PREFS = "UserData";
    private static final String AVATAR_KEY = "avatar_uri";

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        ThemeManager.applyTheme(this);
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_profile);

        userName = findViewById(R.id.profileUserName);
        userEmail = findViewById(R.id.profileEmail);
        profileAvatar = findViewById(R.id.profileAvatar);

        userId = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getInt("user_id", -1);

        // Делаем аватар круглым
        profileAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        profileAvatar.setClipToOutline(true);

        profileAvatar.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setOval(
                        0,
                        0,
                        view.getWidth(),
                        view.getHeight()
                );
            }
        });

        // Выбор фотографии
        avatarPicker = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) {
                        openCropEditor(uri);
                    }
                }
        );

        // Получение обрезанной фотографии
        cropLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {

                    if (result.getResultCode() == RESULT_OK
                            && result.getData() != null) {

                        Uri resultUri = UCrop.getOutput(result.getData());

                        if (resultUri != null) {
                            saveAvatar(resultUri);
                        }

                    } else if (result.getData() != null) {

                        Throwable error = UCrop.getError(result.getData());

                        if (error != null) {
                            showMessage("Ошибка обработки фотографии");
                        }
                    }
                }
        );

        Button myOrdersButton =
                findViewById(R.id.profileMyOrdersButton);

        Button historyButton =
                findViewById(R.id.profileHistoryButton);

        Button favoritesButton =
                findViewById(R.id.profileFavoritesButton);

        Button returnButton =
                findViewById(R.id.profileReturnButton);

        Button supportButton =
                findViewById(R.id.profileSupportButton);

        Button themeButton =
                findViewById(R.id.profileThemeButton);

        Button logoutButton =
                findViewById(R.id.profileLogoutButton);

        TextView editButton =
                findViewById(R.id.profileEditButton);

        loadUserData();
        loadAvatar();

        profileAvatar.setOnClickListener(v ->
                avatarPicker.launch(new String[]{"image/*"})
        );

        editButton.setOnClickListener(v -> editProfile());

        myOrdersButton.setOnClickListener(v -> {
            if (userId != -1) {
                startActivity(new Intent(
                        this,
                        MyOrdersActivity.class
                ));
            } else {
                showMessage("Сначала войдите в аккаунт");
            }
        });

        historyButton.setOnClickListener(v ->
                startActivity(new Intent(
                        this,
                        OrderHistoryActivity.class
                ))
        );

        favoritesButton.setOnClickListener(v ->
                showMessage("Избранное скоро появится")
        );

        returnButton.setOnClickListener(v ->
                showMessage("Возврат товара скоро появится")
        );

        supportButton.setOnClickListener(v ->
                showMessage("Поддержка скоро появится")
        );

        // Переключение темы всего приложения
        themeButton.setOnClickListener(v -> {

            ThemeManager.toggleTheme(this);

            String message = ThemeManager.isDarkMode(this)
                    ? "Тёмная тема включена"
                    : "Светлая тема включена";

            Toast.makeText(
                    this,
                    message,
                    Toast.LENGTH_SHORT
            ).show();
        });

        logoutButton.setOnClickListener(v -> {

            SharedPreferences preferences =
                    getSharedPreferences(PREFS, MODE_PRIVATE);

            preferences.edit()
                    .remove("user_id")
                    .apply();

            Intent intent = new Intent(
                    this,
                    LoginActivity.class
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            finish();
        });
    }

    // Открываем редактор фотографии
    private void openCropEditor(Uri sourceUri) {

        try {

            File destinationFile =
                    new File(getFilesDir(), "profile_avatar.jpg");

            if (destinationFile.exists()) {
                destinationFile.delete();
            }

            Uri destinationUri = Uri.fromFile(destinationFile);

            UCrop.Options options = new UCrop.Options();

            options.setCircleDimmedLayer(true);
            options.setShowCropFrame(false);
            options.setShowCropGrid(false);
            options.setToolbarTitle("Настройка аватара");

            int primaryColor = ContextCompat.getColor(
                    this,
                    R.color.store_primary
            );

            options.setToolbarColor(primaryColor);
            options.setStatusBarColor(primaryColor);

            Intent cropIntent = UCrop.of(
                            sourceUri,
                            destinationUri
                    )
                    .withAspectRatio(1, 1)
                    .withMaxResultSize(800, 800)
                    .withOptions(options)
                    .getIntent(this);

            cropLauncher.launch(cropIntent);

        } catch (Exception e) {

            showMessage("Не удалось открыть редактор");
        }
    }

    // Сохраняем готовую фотографию
    private void saveAvatar(Uri uri) {

        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit()
                .putString(AVATAR_KEY, uri.toString())
                .apply();

        profileAvatar.setImageURI(uri);

        showMessage("Аватар обновлён!");
    }

    // Загружаем сохранённую фотографию
    private void loadAvatar() {

        String avatar = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getString(AVATAR_KEY, null);

        if (avatar != null) {

            try {
                profileAvatar.setImageURI(Uri.parse(avatar));
            } catch (Exception e) {
                showMessage("Не удалось загрузить фотографию");
            }
        }
    }

    // Загружаем данные пользователя
    private void loadUserData() {

        if (userId == -1) {

            userName.setText("Гость");
            userEmail.setText("Войдите в аккаунт");

            return;
        }

        DatabaseHelper helper = new DatabaseHelper(this);
        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT name, login FROM Users WHERE user_id = ?",
                new String[]{String.valueOf(userId)}
        );

        if (cursor.moveToFirst()) {

            userName.setText(cursor.getString(0));
            userEmail.setText(cursor.getString(1));
        }

        cursor.close();
        db.close();
    }

    // Редактирование профиля
    private void editProfile() {

        if (userId == -1) {

            showMessage("Сначала войдите в аккаунт");
            return;
        }

        android.widget.LinearLayout layout =
                new android.widget.LinearLayout(this);

        layout.setOrientation(
                android.widget.LinearLayout.VERTICAL
        );

        layout.setPadding(40, 10, 40, 0);

        EditText nameInput = new EditText(this);
        nameInput.setHint("Ваше имя");
        nameInput.setText(userName.getText().toString());

        EditText emailInput = new EditText(this);
        emailInput.setHint("Электронная почта");

        emailInput.setInputType(
                android.text.InputType.TYPE_CLASS_TEXT |
                        android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );

        emailInput.setText(userEmail.getText().toString());

        int textColor = ContextCompat.getColor(
                this,
                R.color.store_text
        );

        int hintColor = ContextCompat.getColor(
                this,
                R.color.store_text_secondary
        );

        nameInput.setTextColor(textColor);
        nameInput.setHintTextColor(hintColor);

        emailInput.setTextColor(textColor);
        emailInput.setHintTextColor(hintColor);

        layout.addView(nameInput);
        layout.addView(emailInput);

        new AlertDialog.Builder(this)
                .setTitle("Редактировать профиль")
                .setView(layout)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", (dialog, which) -> {

                    String newName = nameInput.getText()
                            .toString()
                            .trim();

                    String newEmail = emailInput.getText()
                            .toString()
                            .trim();

                    if (newName.isEmpty()
                            || newEmail.isEmpty()
                            || !android.util.Patterns.EMAIL_ADDRESS
                            .matcher(newEmail)
                            .matches()) {

                        showMessage(
                                "Проверьте имя и электронную почту"
                        );

                        return;
                    }

                    ContentValues values = new ContentValues();

                    values.put("name", newName);
                    values.put("login", newEmail);

                    DatabaseHelper helper =
                            new DatabaseHelper(this);

                    SQLiteDatabase db =
                            helper.getWritableDatabase();

                    try {

                        int result = db.update(
                                "Users",
                                values,
                                "user_id = ?",
                                new String[]{
                                        String.valueOf(userId)
                                }
                        );

                        if (result > 0) {

                            userName.setText(newName);
                            userEmail.setText(newEmail);

                            showMessage("Данные сохранены");

                        } else {

                            showMessage(
                                    "Не удалось сохранить данные"
                            );
                        }

                    } catch (Exception e) {

                        showMessage(
                                "Эта почта уже используется"
                        );

                    } finally {

                        db.close();
                    }
                })
                .show();
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
