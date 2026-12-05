package com.itismob.s03.group2.KaBarangay.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.itismob.s03.group2.KaBarangay.R;
import com.itismob.s03.group2.KaBarangay.models.CitizenModel;
import com.itismob.s03.group2.KaBarangay.network.ApiClient;
import com.itismob.s03.group2.KaBarangay.session.SessionManager;
import com.itismob.s03.group2.KaBarangay.utils.UiUtil;

import org.json.JSONObject;

public class LoginActivity extends AppCompatActivity {

    public static final String EXTRA_PREFILL_EMAIL = "extra_prefill_email";
    public static final String EXTRA_SIGNUP_SUCCESS = "extra_signup_success";

    private EditText etEmail;
    private EditText etPassword;
    private CheckBox chkRemember;
    private Button btnLogin;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);

        // "Tandaan ang aking account": skip login while the saved token is still valid.
        if (sessionManager.hasRememberedSession()) {
            openHome();
            return;
        }

        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.activity_login_et_email);
        etPassword = findViewById(R.id.activity_login_et_password);
        chkRemember = findViewById(R.id.activity_login_chk_remember);
        btnLogin = findViewById(R.id.activity_login_btn_login);
        TextView tvForgot = findViewById(R.id.activity_login_tv_forgot_password);
        TextView tvSignup = findViewById(R.id.activity_login_tv_signup);
        LinearLayout llGoogle = findViewById(R.id.activity_login_ll_google);
        ImageView ivToggle = findViewById(R.id.activity_login_iv_toggle_password);

        UiUtil.attachPasswordToggle(etPassword, ivToggle);

        // Coming from a successful signup
        String prefill = getIntent().getStringExtra(EXTRA_PREFILL_EMAIL);
        if (prefill != null) {
            etEmail.setText(prefill);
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
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        etEmail.setError(null);
        etPassword.setError(null);

        if (email.isEmpty()) {
            etEmail.setError(getString(R.string.login_error_email_empty));
            etEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.login_error_email_invalid));
            etEmail.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            etPassword.setError(getString(R.string.login_error_password_empty));
            etPassword.requestFocus();
            return;
        }

        btnLogin.setEnabled(false);
        ApiClient.login(email, password, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject body) {
                btnLogin.setEnabled(true);
                String token = body.optString("token", "");
                if (token.isEmpty()) {
                    Toast.makeText(LoginActivity.this, R.string.login_error_invalid, Toast.LENGTH_SHORT).show();
                    return;
                }
                CitizenModel citizen = CitizenModel.fromJson(body.optJSONObject("data"));
                sessionManager.saveSession(token, citizen, chkRemember.isChecked());
                openHome();
            }

            @Override
            public void onError(String message, boolean networkError) {
                btnLogin.setEnabled(true);
                // Server messages: "Invalid email or password", "Account is deactivated", ...
                Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void openHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
