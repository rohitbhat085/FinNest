package com.example.personalexpensetracker.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.util.Size;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.FocusMeteringAction;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.MeteringPoint;
import androidx.camera.core.Preview;
import androidx.camera.core.TorchState;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.mlkit.vision.MlKitAnalyzer;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.example.personalexpensetracker.BuildConfig;
import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.models.ScannedExpenseData;
import com.example.personalexpensetracker.utils.QrContentParser;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.interfaces.Detector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import com.google.common.util.concurrent.ListenableFuture;

public class BarcodeScannerActivity extends AppCompatActivity {

    private static final String TAG = "FinNestScanner";
    private static final long NO_CODE_TIMEOUT_MS = 9000L;

    private PreviewView previewView;
    private TextView tvScannerTitle;
    private TextView tvScanStatus;
    private ImageButton btnFlash;
    private MaterialCardView scanFrame;

    private ProcessCameraProvider cameraProvider;
    private Camera camera;
    private ImageAnalysis barcodeAnalysis;
    private BarcodeScanner barcodeScanner;
    private ExecutorService cameraExecutor;
    private Runnable noCodeRunnable;

    private final AtomicBoolean barcodeHandled = new AtomicBoolean(false);
    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startCamera();
                } else {
                    showPermissionDeniedDialog();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_barcode_scanner);

        previewView = findViewById(R.id.previewView);
        tvScannerTitle = findViewById(R.id.tvScannerTitle);
        tvScanStatus = findViewById(R.id.tvScanStatus);
        btnFlash = findViewById(R.id.btnFlash);
        scanFrame = findViewById(R.id.scanFrame);

        tvScannerTitle.setText(R.string.scan_title_barcode);
        showStatus(getString(R.string.scan_barcode_hint));
        cameraExecutor = Executors.newSingleThreadExecutor();

        findViewById(R.id.btnCloseScanner).setOnClickListener(v -> finish());
        btnFlash.setOnClickListener(v -> toggleFlash());
        previewView.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                v.performClick();
                focusAt(event.getX(), event.getY());
            }
            return false;
        });

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            showPermissionRationale();
        }
    }

    private void showPermissionRationale() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.scan_camera_permission_title)
                .setMessage(R.string.scan_camera_permission_message)
                .setNegativeButton(R.string.scan_continue_without_camera,
                        (dialog, which) -> finish())
                .setPositiveButton(android.R.string.ok,
                        (dialog, which) ->
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA))
                .setCancelable(false)
                .show();
    }

    private void showPermissionDeniedDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.scan_camera_denied_title)
                .setMessage(R.string.scan_camera_denied_message)
                .setNegativeButton(R.string.scan_continue_without_camera,
                        (dialog, which) -> finish())
                .setPositiveButton(R.string.scan_open_settings, (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                    finish();
                })
                .setCancelable(false)
                .show();
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> providerFuture =
                ProcessCameraProvider.getInstance(this);
        providerFuture.addListener(() -> {
            try {
                cameraProvider = providerFuture.get();
                if (!cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                    showStatus(getString(R.string.scan_camera_error));
                    return;
                }

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                BarcodeScannerOptions options = new BarcodeScannerOptions.Builder()
                        .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                        .build();
                barcodeScanner = BarcodeScanning.getClient(options);
                barcodeHandled.set(false);
                barcodeAnalysis = new ImageAnalysis.Builder()
                        .setTargetResolution(new Size(1280, 720))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                barcodeAnalysis.setAnalyzer(cameraExecutor, new MlKitAnalyzer(
                        Collections.<Detector<?>>singletonList(barcodeScanner),
                        ImageAnalysis.COORDINATE_SYSTEM_ORIGINAL,
                        ContextCompat.getMainExecutor(this),
                        this::handleBarcodeResult));

                camera = cameraProvider.bindToLifecycle(
                        this, CameraSelector.DEFAULT_BACK_CAMERA, preview, barcodeAnalysis);
                updateFlashButton();
                scheduleRetryHint();
                previewView.post(() -> focusAt(
                        previewView.getWidth() / 2f, previewView.getHeight() / 2f));
            } catch (Exception e) {
                debugLog("Camera start failed: " + e.getClass().getSimpleName());
                showStatus(getString(R.string.scan_camera_error));
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void scheduleRetryHint() {
        cancelRetryHint();
        noCodeRunnable = () -> {
            if (!barcodeHandled.get()) {
                showStatus(getString(R.string.scan_no_code_retry));
            }
        };
        scanFrame.postDelayed(noCodeRunnable, NO_CODE_TIMEOUT_MS);
    }

    private void cancelRetryHint() {
        if (noCodeRunnable != null) {
            scanFrame.removeCallbacks(noCodeRunnable);
            noCodeRunnable = null;
        }
    }

    private void focusAt(float x, float y) {
        if (camera == null || previewView.getWidth() == 0 || previewView.getHeight() == 0) {
            return;
        }
        try {
            MeteringPoint point = previewView.getMeteringPointFactory().createPoint(x, y);
            FocusMeteringAction action = new FocusMeteringAction.Builder(point)
                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                    .build();
            camera.getCameraControl().startFocusAndMetering(action);
        } catch (RuntimeException e) {
            debugLog("Autofocus unavailable: " + e.getClass().getSimpleName());
        }
    }

    private void handleBarcodeResult(MlKitAnalyzer.Result result) {
        if (barcodeHandled.get() || result == null || barcodeScanner == null) {
            return;
        }
        if (result.getThrowable(barcodeScanner) != null) {
            debugLog("Detector error");
            showStatus(getString(R.string.scan_camera_error));
            return;
        }
        List<Barcode> barcodes = result.getValue(barcodeScanner);
        if (barcodes == null || barcodes.isEmpty()) {
            return;
        }

        List<ScannedExpenseData> parsed = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Barcode barcode : barcodes) {
            String value = barcode.getRawValue();
            if (value == null || value.trim().isEmpty() || !seen.add(value)) {
                continue;
            }
            int format = barcode.getFormat();
            if (format == Barcode.FORMAT_UNKNOWN) {
                continue;
            }
            debugLog("QR detected. Format=" + QrContentParser.formatName(format)
                    + " raw=" + ScannedExpenseData.mask(value));
            ScannedExpenseData data = QrContentParser.parse(format, value);
            debugLog("Parser selected: " + data.getPayloadType());
            debugLog("Amount field identified: " + data.getAmountSource());
            debugLog("Parsed numeric amount: " + (data.getAmount() == null
                    ? "none" : QrContentParser.formatScannedAmount(data.getAmount())));
            debugLog("Amount validation result: " + data.getStatus());
            parsed.add(data);
        }
        if (parsed.isEmpty()) {
            showStatus(getString(R.string.scan_unsupported));
            return;
        }
        if (barcodeHandled.compareAndSet(false, true)) {
            cancelRetryHint();
            barcodeAnalysis.clearAnalyzer();
            finishWithResult(combineResults(parsed));
        }
    }

    private ScannedExpenseData combineResults(List<ScannedExpenseData> parsed) {
        ScannedExpenseData merged = ScannedExpenseData.merge(parsed);
        if (merged.getDetectedCodes().size() > 1 && merged.getMessage() == null) {
            merged.setMessage(getString(R.string.scan_multiple_codes));
        }
        return merged;
    }

    private void finishWithResult(ScannedExpenseData result) {
        result.setScanId(System.nanoTime());
        if (result.getMessage() == null) {
            result.setMessage(getString(messageFor(result)));
        }
        Toast.makeText(this, getString(R.string.scan_barcode_detected,
                result.getBarcodeFormat()), Toast.LENGTH_SHORT).show();
        showStatus(getString(R.string.scan_barcode_detected, result.getBarcodeFormat()));
        debugLog("Result status=" + result.getStatus() + " message=" + result.getMessage());
        scanFrame.postDelayed(() -> {
            Intent data = new Intent();
            result.writeToIntent(data);
            debugLog("Intent transfer completed: amount extra="
                    + (result.hasAmount() ? QrContentParser.formatScannedAmount(result.getAmount())
                    : "not set"));
            setResult(RESULT_OK, data);
            finish();
        }, 250);
    }

    private int messageFor(ScannedExpenseData result) {
        switch (result.getStatus()) {
            case CONFIRMED:
                return R.string.scan_result_confirmed;
            case AMBIGUOUS:
                return R.string.scan_result_ambiguous;
            case UNSUPPORTED:
                return R.string.scan_result_unsupported;
            default:
                return R.string.scan_amount_missing;
        }
    }

    private void showStatus(String message) {
        if (tvScanStatus != null) {
            tvScanStatus.setText(message);
        }
    }

    private void debugLog(String message) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message);
        }
    }

    private void toggleFlash() {
        if (camera == null || camera.getCameraInfo() == null
                || !camera.getCameraInfo().hasFlashUnit()) {
            showStatus(getString(R.string.scan_flash_unavailable));
            return;
        }
        Integer state = camera.getCameraInfo().getTorchState().getValue();
        boolean enable = state == null || state != TorchState.ON;
        camera.getCameraControl().enableTorch(enable).addListener(
                this::updateFlashButton, ContextCompat.getMainExecutor(this));
    }

    private void updateFlashButton() {
        if (camera == null || camera.getCameraInfo() == null
                || !camera.getCameraInfo().hasFlashUnit()) {
            btnFlash.setEnabled(false);
            btnFlash.setAlpha(0.45f);
            return;
        }
        btnFlash.setEnabled(true);
        Integer state = camera.getCameraInfo().getTorchState().getValue();
        btnFlash.setAlpha(state != null && state == TorchState.ON ? 1f : 0.7f);
    }

    @Override
    protected void onDestroy() {
        cancelRetryHint();
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
        if (barcodeScanner != null) {
            barcodeScanner.close();
        }
        if (cameraExecutor != null) {
            cameraExecutor.shutdown();
        }
        super.onDestroy();
    }
}
