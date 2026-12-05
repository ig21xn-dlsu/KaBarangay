package com.itismob.s03.group2.KaBarangay.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.itismob.s03.group2.KaBarangay.database.DatabaseHelper;
import com.itismob.s03.group2.KaBarangay.models.UserModel;
import com.itismob.s03.group2.KaBarangay.session.SessionManager;
import com.itismob.s03.group2.KaBarangay.utils.UiUtil;
import com.itismob.s03.group2.KaBarangay.R;


public class LoginActivity extends AppCompatActivity {

    public static final String EXTRA_PREFILL_IDENTIFIER = "extra_prefill_identifier";
    public static final String EXTRA_SIGNUP_SUCCESS = "extra_signup_success";

    private EditText etIdentifier;
    private EditText etPassword;
    private CheckBox chkRemember;
    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        databaseHelper = new DatabaseHelper(this);

        // "Tandaan ang aking account": skip login if a remembered user still exists.
        if (sessionManager.hasRememberedSession()
                && databaseHelper.getUserById(sessionManager.getUserId()) != null) {
            openHome(sessionManager.getUserId());
            return;
        }

        setContentView(R.layout.activity_login);

        etIdentifier = findViewById(R.id.activity_login_et_identifier);
        etPassword = findViewById(R.id.activity_login_et_password);
        chkRemember = findViewById(R.id.activity_login_chk_remember);
        Button btnLogin = findViewById(R.id.activity_login_btn_login);
        TextView tvForgot = findViewById(R.id.activity_login_tv_forgot_password);
        TextView tvSignup = findViewById(R.id.activity_login_tv_signup);
        LinearLayout llGoogle = findViewById(R.id.activity_login_ll_google);
        ImageView ivToggle = findViewById(R.id.activity_login_iv_toggle_password);

        UiUtil.attachPasswordToggle(etPassword, ivToggle);

        // Coming from a successful signup
        String prefill = getIntent().getStringExtra(EXTRA_PREFILL_IDENTIFIER);
        if (prefill != null) {
            etIdentifier.setText(prefill);
            etPassword.requestFocus();
        }
        if (getIntent().getBooleanExtra(EXTRA_SIGNUP_SUCCESS, false)) {
            Toast.makeText(this, R.string.login_signup_success, Toast.LENGTH_LONG).show();
        }

        btnLogin.setOnClickListener(v -> attemptLogin());
        tvSignup.setOnClickListener(v -> startActivity(new Intent(this, SignupActivity.class)));
        tvForgot.setOnClickListener(v ->
                Toast.makeText(this, R.string.login_forgot_soon, Toast.LENGTH_SHORT).show());
        llGoogle.setOnClickListener(v ->
                Toast.makeText(this, R.string.login_google_soon, Toast.LENGTH_SHORT).show());
    }

    private void attemptLogin() {
        String identifier = etIdentifier.getText().toString().trim();
        String password = etPassword.getText().toString();

        etIdentifier.setError(null);
        etPassword.setError(null);

        if (identifier.isEmpty()) {
            etIdentifier.setError(getString(R.string.login_error_identifier_empty));
            etIdentifier.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            etPassword.setError(getString(R.string.login_error_password_empty));
            etPassword.requestFocus();
            return;
        }

        UserModel user = databaseHelper.authenticate(identifier, password);
        if (user == null) {
            Toast.makeText(this, R.string.login_error_invalid, Toast.LENGTH_SHORT).show();
            return;
        }

        sessionManager.saveSession(user.getId(), chkRemember.isChecked());
        openHome(user.getId());
    }

    private void openHome(long userId) {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
