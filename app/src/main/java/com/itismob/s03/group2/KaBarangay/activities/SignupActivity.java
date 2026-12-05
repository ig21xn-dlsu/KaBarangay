package com.itismob.s03.group2.KaBarangay.activities;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.StyleSpan;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.itismob.s03.group2.KaBarangay.R;
import com.itismob.s03.group2.KaBarangay.network.ApiClient;
import com.itismob.s03.group2.KaBarangay.utils.UiUtil;

import org.json.JSONObject;

public class SignupActivity extends AppCompatActivity {

    private EditText etFirstName;
    private EditText etLastName;
    private EditText etEmail;
    private EditText etIdPath;
    private EditText etPassword;
    private EditText etConfirmPassword;
    private CheckBox chkTerms;
    private Button btnSignup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        etFirstName = findViewById(R.id.activity_signup_et_first_name);
        etLastName = findViewById(R.id.activity_signup_et_last_name);
        etEmail = findViewById(R.id.activity_signup_et_email);
        etIdPath = findViewById(R.id.activity_signup_et_id_path);
        etPassword = findViewById(R.id.activity_signup_et_password);
        etConfirmPassword = findViewById(R.id.activity_signup_et_confirm_password);
        chkTerms = findViewById(R.id.activity_signup_chk_terms);
        btnSignup = findViewById(R.id.activity_signup_btn_signup);
        TextView tvLogin = findViewById(R.id.activity_signup_tv_login);
        TextView tvTerms = findViewById(R.id.activity_signup_tv_terms);

        UiUtil.attachPasswordToggle(etPassword,
                (ImageView) findViewById(R.id.activity_signup_iv_toggle_password));
        UiUtil.attachPasswordToggle(etConfirmPassword,
                (ImageView) findViewById(R.id.activity_signup_iv_toggle_confirm_password));

        setUpTermsText(tvTerms);

        // Sign Up is only usable while the terms checkbox is ticked.
        btnSignup.setEnabled(chkTerms.isChecked());
        chkTerms.setOnCheckedChangeListener((button, isChecked) -> btnSignup.setEnabled(isChecked));

        btnSignup.setOnClickListener(v -> attemptSignup());
        tvLogin.setOnClickListener(v -> finish()); // back to the login screen
    }

    private void setUpTermsText(TextView tvTerms) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.append(getString(R.string.signup_terms_prefix));
        appendLink(sb, getString(R.string.signup_terms_tos), R.string.terms_dialog_tos_title);
        sb.append(getString(R.string.signup_terms_middle));
        appendLink(sb, getString(R.string.signup_terms_privacy), R.string.terms_dialog_privacy_title);
        sb.append(getString(R.string.signup_terms_suffix));
        tvTerms.setText(sb);
        tvTerms.setMovementMethod(LinkMovementMethod.getInstance());
        tvTerms.setHighlightColor(android.graphics.Color.TRANSPARENT);
    }

    private void appendLink(SpannableStringBuilder sb, String text, final int dialogTitleRes) {
        int start = sb.length();
        sb.append(text);
        sb.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                showPlaceholderDialog(dialogTitleRes);
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                ds.setColor(ContextCompat.getColor(SignupActivity.this, R.color.itismob_green));
                ds.setUnderlineText(true);
                ds.setFakeBoldText(true);
            }
        }, start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new StyleSpan(Typeface.BOLD), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private void showPlaceholderDialog(int titleRes) {
        new AlertDialog.Builder(this)
                .setTitle(titleRes)
                .setMessage(R.string.terms_dialog_placeholder)
                .setPositiveButton(R.string.dialog_close, null)
                .show();
    }

    private void attemptSignup() {
        // Guard in code too, not only through the disabled button.
        if (!chkTerms.isChecked()) {
            Toast.makeText(this, R.string.signup_error_terms, Toast.LENGTH_SHORT).show();
            return;
        }

        final String firstName = etFirstName.getText().toString().trim();
        final String lastName = etLastName.getText().toString().trim();
        final String email = etEmail.getText().toString().trim();
        final String idPath = etIdPath.getText().toString().trim(); // optional
        String password = etPassword.getText().toString();
        String confirm = etConfirmPassword.getText().toString();

        // Required by the API: firstName, lastName, email, password
        if (firstName.isEmpty()) { fail(etFirstName, R.string.signup_error_first_name); return; }
        if (lastName.isEmpty()) { fail(etLastName, R.string.signup_error_last_name); return; }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { fail(etEmail, R.string.signup_error_email); return; }
        if (password.length() < 8) { fail(etPassword, R.string.signup_error_password_short); return; }
        if (!password.equals(confirm)) { fail(etConfirmPassword, R.string.signup_error_password_mismatch); return; }

        btnSignup.setEnabled(false);
        ApiClient.register(firstName, lastName, email, password, idPath, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject body) {
                // Signup done -> go to the login page with the email prefilled.
                Intent intent = new Intent(SignupActivity.this, LoginActivity.class);
                intent.putExtra(LoginActivity.EXTRA_PREFILL_EMAIL, email);
                intent.putExtra(LoginActivity.EXTRA_SIGNUP_SUCCESS, true);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(String message, boolean networkError) {
                btnSignup.setEnabled(chkTerms.isChecked());
                if (!networkError && message.toLowerCase().contains("email")) {
                    // e.g. "Email is already registered"
                    etEmail.setError(message);
                    etEmail.requestFocus();
                } else {
                    Toast.makeText(SignupActivity.this, message, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void fail(EditText field, int messageRes) {
        field.setError(getString(messageRes));
        field.requestFocus();
    }
}
