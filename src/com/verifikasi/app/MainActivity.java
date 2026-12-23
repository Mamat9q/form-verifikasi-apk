package com.verifikasi.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_LOCATION = 1001;
    private static final int REQ_CAMERA = 1002;
    private static final int REQ_TAKE_SELFIE = 1003;

    // Email tujuan penerima data verifikasi
    private static final String TARGET_EMAIL = "matlailpajri1@gmail.com";

    // Tempel URL Web App Google Apps Script di sini agar pengiriman otomatis di latar belakang
    private static final String DEFAULT_WEBHOOK_URL = "";

    private EditText etNama, etPhone, etEmail, etEmergencyName, etEmergencyPhone, etWebhookUrl;
    private TextView tvGpsStatus, tvSelfieStatus;
    private ImageView ivSelfiePreview;
    private Button btnGetGps, btnTakeSelfie, btnSubmit;

    private Double currentLat = null;
    private Double currentLng = null;
    private String gpsTimestamp = null;
    private Bitmap selfieBitmap = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etNama = findViewById(R.id.etNama);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etEmergencyName = findViewById(R.id.etEmergencyName);
        etEmergencyPhone = findViewById(R.id.etEmergencyPhone);
        etWebhookUrl = findViewById(R.id.etWebhookUrl);
        tvGpsStatus = findViewById(R.id.tvGpsStatus);
        tvSelfieStatus = findViewById(R.id.tvSelfieStatus);
        ivSelfiePreview = findViewById(R.id.ivSelfiePreview);
        btnGetGps = findViewById(R.id.btnGetGps);
        btnTakeSelfie = findViewById(R.id.btnTakeSelfie);
        btnSubmit = findViewById(R.id.btnSubmit);

        if (!DEFAULT_WEBHOOK_URL.isEmpty()) {
            etWebhookUrl.setText(DEFAULT_WEBHOOK_URL);
        }

        btnGetGps.setOnClickListener(v -> checkAndRequestGps());
        btnTakeSelfie.setOnClickListener(v -> checkAndOpenCamera());
        btnSubmit.setOnClickListener(v -> validateAndSubmit());
    }

    private void checkAndRequestGps() {
        boolean fine = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (fine || coarse) {
            fetchGpsLocation();
        } else {
            requestPermissions(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            }, REQ_LOCATION);
        }
    }

    private void fetchGpsLocation() {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        boolean gpsEnabled = lm.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean netEnabled = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER);

        if (!gpsEnabled && !netEnabled) {
            new AlertDialog.Builder(this)
                .setTitle("GPS Belum Aktif")
                .setMessage("Mohon aktifkan GPS di pengaturan perangkat untuk melanjutkan verifikasi.")
                .setPositiveButton("Buka Pengaturan", (d, w) ->
                    startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)))
                .setNegativeButton("Batal", null)
                .show();
            return;
        }

        tvGpsStatus.setText("Status: Mencari koordinat GPS...");
        try {
            Location lastGps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            Location lastNet = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            Location initial = lastGps != null ? lastGps : lastNet;
            if (initial != null) {
                updateLocationUi(initial);
            }

            String provider = gpsEnabled ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
            LocationListener listener = new LocationListener() {
                @Override
                public void onLocationChanged(Location location) {
                    updateLocationUi(location);
                    lm.removeUpdates(this);
                }
            };
            lm.requestLocationUpdates(provider, 1000L, 1f, listener);
        } catch (SecurityException e) {
            Toast.makeText(this, "Izin lokasi ditolak.", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateLocationUi(Location loc) {
        currentLat = loc.getLatitude();
        currentLng = loc.getLongitude();
        gpsTimestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
        tvGpsStatus.setText("Lokasi terverifikasi:\nLat: " + currentLat + "\nLng: " + currentLng + "\nWaktu: " + gpsTimestamp);
        tvGpsStatus.setTextColor(0xFF059669);
    }

    private void checkAndOpenCamera() {
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
        }
    }

    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        intent.putExtra("android.intent.extras.CAMERA_FACING", 1);
        intent.putExtra("android.intent.extras.LENS_FACING_FRONT", 1);
        intent.putExtra("android.intent.extra.USE_FRONT_CAMERA", true);
        try {
            startActivityForResult(intent, REQ_TAKE_SELFIE);
        } catch (Exception e) {
            Toast.makeText(this, "Gagal membuka kamera: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchGpsLocation();
            } else {
                Toast.makeText(this, "Izin lokasi diperlukan untuk verifikasi GPS.", Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == REQ_CAMERA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "Izin kamera diperlukan untuk mengambil swafoto.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_TAKE_SELFIE && resultCode == RESULT_OK && data != null && data.getExtras() != null) {
            Bitmap bmp = (Bitmap) data.getExtras().get("data");
            if (bmp != null) {
                selfieBitmap = bmp;
                ivSelfiePreview.setImageBitmap(bmp);
                ivSelfiePreview.setVisibility(View.VISIBLE);
                tvSelfieStatus.setText("Status: Swafoto berhasil diambil");
                tvSelfieStatus.setTextColor(0xFF059669);
            }
        }
    }

    private void validateAndSubmit() {
        String nama = etNama.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String emergencyName = etEmergencyName.getText().toString().trim();
        String emergencyPhone = etEmergencyPhone.getText().toString().trim();
        String webhookUrl = etWebhookUrl.getText().toString().trim();

        if (nama.isEmpty() || phone.isEmpty() || email.isEmpty()) {
            Toast.makeText(this, "Nama, Nomor HP, dan Email wajib diisi.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (emergencyName.isEmpty() || emergencyPhone.isEmpty()) {
            Toast.makeText(this, "Kontak darurat wajib diisi secara manual.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (currentLat == null || currentLng == null) {
            Toast.makeText(this, "Silakan ambil lokasi GPS terlebih dahulu.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selfieBitmap == null) {
            Toast.makeText(this, "Silakan ambil swafoto terlebih dahulu.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            String base64Selfie = bitmapToBase64(selfieBitmap);
            JSONObject payload = new JSONObject();
            payload.put("nama", nama);
            payload.put("phone", phone);
            payload.put("email", email);
            payload.put("emergency_contact_name", emergencyName);
            payload.put("emergency_contact_phone", emergencyPhone);
            payload.put("latitude", currentLat);
            payload.put("longitude", currentLng);
            payload.put("gps_timestamp", gpsTimestamp);
            payload.put("selfie_base64", base64Selfie);

            if (webhookUrl.isEmpty()) {
                String subject = "Data Verifikasi - " + nama;
                String body = "Data Verifikasi Baru:\n\n" +
                    "Nama: " + nama + "\n" +
                    "Nomor HP: " + phone + "\n" +
                    "Email: " + email + "\n" +
                    "Kontak Darurat: " + emergencyName + " (" + emergencyPhone + ")\n" +
                    "Lokasi GPS: " + currentLat + ", " + currentLng + "\n" +
                    "Google Maps: https://maps.google.com/?q=" + currentLat + "," + currentLng + "\n" +
                    "Waktu GPS: " + gpsTimestamp + "\n\n" +
                    "(Catatan: Untuk melampirkan foto swafoto otomatis di latar belakang, pasang URL Google Apps Script di kolom Tujuan Pengiriman Data.)";

                Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
                emailIntent.setData(android.net.Uri.parse("mailto:" + TARGET_EMAIL));
                emailIntent.putExtra(Intent.EXTRA_SUBJECT, subject);
                emailIntent.putExtra(Intent.EXTRA_TEXT, body);
                try {
                    startActivity(Intent.createChooser(emailIntent, "Kirim Verifikasi ke " + TARGET_EMAIL));
                } catch (Exception ex) {
                    Toast.makeText(this, "Aplikasi email tidak ditemukan di perangkat.", Toast.LENGTH_LONG).show();
                }
                return;
            }

            btnSubmit.setEnabled(false);
            btnSubmit.setText("Mengirim...");

            new Thread(() -> {
                try {
                    HttpURLConnection conn = (HttpURLConnection) new URL(webhookUrl).openConnection();
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(15000);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    try (OutputStreamWriter writer = new OutputStreamWriter(conn.getOutputStream())) {
                        writer.write(payload.toString());
                    }
                    int code = conn.getResponseCode();
                    conn.disconnect();

                    runOnUiThread(() -> {
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText("Kirim Data Verifikasi");
                        if (code >= 200 && code < 300) {
                            Toast.makeText(this, "Data berhasil dikirim! (HTTP " + code + ")", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this, "Gagal mengirim data (HTTP " + code + ").", Toast.LENGTH_LONG).show();
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> {
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText("Kirim Data Verifikasi");
                        Toast.makeText(this, "Error pengiriman: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
                }
            }).start();
        } catch (Exception e) {
            Toast.makeText(this, "Error membuat payload: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private String bitmapToBase64(Bitmap bitmap) {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 75, stream);
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP);
    }
}
