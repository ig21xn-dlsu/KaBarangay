package com.itismob.s03.group2.KaBarangay.activities;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.itismob.s03.group2.KaBarangay.R;
import com.itismob.s03.group2.KaBarangay.network.ApiClient;
import com.itismob.s03.group2.KaBarangay.session.SessionManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

public class BookingRequestActivity extends AppCompatActivity {
	public static final String EXTRA_EQUIPMENT_TITLE = "equipment_title";
	private TextView tvDate;
	private TextView tvTime;
	private String equipmentName;
	private Button btnSubmit;
	private SessionManager sessionManager;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		EdgeToEdge.enable(this);
		setContentView(R.layout.activity_booking_request);
		ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
			Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
			v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
			return insets;
		});

		equipmentName = getIntent().getStringExtra(EXTRA_EQUIPMENT_TITLE);
		TextView selectedEquipment = findViewById(R.id.tvSelectedEquipment);
		selectedEquipment.setText(equipmentName);
		findViewById(R.id.btnBack).setOnClickListener(v -> finish());
		tvDate = findViewById(R.id.tvBookingDate);
		tvTime = findViewById(R.id.tvBookingTime);
		btnSubmit = findViewById(R.id.btnSubmitBooking);
		sessionManager = new SessionManager(this);
		findViewById(R.id.btnChooseDate).setOnClickListener(v -> chooseDate());
		findViewById(R.id.btnChooseTime).setOnClickListener(v -> chooseTime());
		btnSubmit.setOnClickListener(v -> submitRequest());
	}

	private void chooseDate() {
		Calendar now = Calendar.getInstance();
		new DatePickerDialog(this, (view, year, month, day) -> {
			String apiDate = String.format(Locale.ROOT, "%04d-%02d-%02d", year, month + 1, day);
			String displayDate = String.format(Locale.ROOT, "%02d/%02d/%04d", month + 1, day, year);
			tvDate.setText(apiDate);
			((TextView) findViewById(R.id.btnChooseDate)).setText("Petsa\n" + displayDate);
		    },
				now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show();
	}

	private void chooseTime() {
		Calendar now = Calendar.getInstance();
		new TimePickerDialog(this, (view, hour, minute) -> {
			String time = String.format("%02d:%02d", hour, minute);
			tvTime.setText(time);
			((TextView) findViewById(R.id.btnChooseTime)).setText("Oras\n" + time);
		    },
				now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false).show();
	}

	private void submitRequest() {
		EditText purpose = findViewById(R.id.etPurpose);
		EditText quantity = findViewById(R.id.etQuantity);
		EditText contactNumber = findViewById(R.id.etContactNumber);
		String purposeValue = purpose.getText().toString().trim();
		String bookingDate = tvDate.getText().toString().trim();
		String bookingTime = tvTime.getText().toString().trim();

		if (equipmentName == null || equipmentName.trim().isEmpty()) {
			Toast.makeText(this, "Pumili muna ng kagamitan.", Toast.LENGTH_SHORT).show();
			return;
		}
		if (purposeValue.isEmpty()) {
			purpose.setError("Ilagay ang layunin ng request");
			return;
		}
		if (bookingDate.isEmpty()) {
			Toast.makeText(this, "Pumili ng petsa ng booking.", Toast.LENGTH_SHORT).show();
			return;
		}
		if (bookingTime.isEmpty()) {
			Toast.makeText(this, "Pumili ng oras ng booking.", Toast.LENGTH_SHORT).show();
			return;
		}

		String token = sessionManager.getToken();
		if (token == null || token.trim().isEmpty()) {
			Toast.makeText(this, "Mag-login muli bago magsumite ng request.", Toast.LENGTH_LONG).show();
			return;
		}

		JSONObject body = new JSONObject();
		try {
			body.put("nameOfEquipment", equipmentName);
			body.put("purpose", purposeValue);
			body.put("bookingDate", bookingDate);
			body.put("bookingTime", bookingTime);

			String quantityValue = quantity.getText().toString().trim();
			if (!quantityValue.isEmpty()) {
				int units = Integer.parseInt(quantityValue);
				if (units < 1) {
					quantity.setError("Dapat hindi bababa sa 1");
					return;
				}
				body.put("quantity", units);
			}

			String contactValue = contactNumber.getText().toString().trim();
			if (!contactValue.isEmpty()) body.put("contactNumber", contactValue);
		} catch (NumberFormatException e) {
			quantity.setError("Maglagay ng wastong dami");
			return;
		} catch (JSONException e) {
			Toast.makeText(this, "Hindi maihanda ang request.", Toast.LENGTH_LONG).show();
			return;
		}

		btnSubmit.setEnabled(false);
		ApiClient.postAuthenticatedJson("/api/equipment-requests", body, token, new ApiClient.Callback() {
			@Override
			public void onSuccess(JSONObject response) {
				btnSubmit.setEnabled(true);
				JSONObject data = response.optJSONObject("data");
				String uuid = data == null ? "" : data.optString("uuid", "");
				String status = data == null ? "" : data.optString("status", "");
				String message = "Nasumite ang iyong equipment request.";
				if (!uuid.isEmpty()) message += "\nTracking number: " + uuid;
				if (!status.isEmpty()) message += "\nStatus: " + status;

				new AlertDialog.Builder(BookingRequestActivity.this)
						.setTitle("Matagumpay na naisumite")
						.setMessage(message)
						.setPositiveButton("Sige", (dialog, which) -> finish())
						.show();
			}

			@Override
			public void onError(String message, boolean networkError) {
				btnSubmit.setEnabled(true);
				Toast.makeText(BookingRequestActivity.this, message, Toast.LENGTH_LONG).show();
			}
		});
	}
}
