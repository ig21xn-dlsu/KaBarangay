package com.itismob.s03.group2.KaBarangay.utils;


import android.text.InputType;
import android.widget.EditText;
import android.widget.ImageView;
import com.itismob.s03.group2.KaBarangay.R;


/** Small shared UI helpers. */
public final class UiUtil {

    private UiUtil() { }

    /** Makes the eye icon show/hide the password in the given field. */
    public static void attachPasswordToggle(final EditText editText, final ImageView toggle) {
        toggle.setImageResource(R.drawable.ic_visibility);
        toggle.setOnClickListener(v -> {
            boolean hidden = (editText.getInputType() & InputType.TYPE_TEXT_VARIATION_PASSWORD) != 0;
            int selection = editText.getSelectionEnd();
            if (hidden) {
                editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                toggle.setImageResource(R.drawable.ic_visibility_off);
            } else {
                editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                toggle.setImageResource(R.drawable.ic_visibility);
            }
            editText.setSelection(Math.max(selection, 0));
        });
    }
}

