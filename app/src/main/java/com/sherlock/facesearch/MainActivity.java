package com.sherlock.facesearch;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ImageView imagePreview;
    private FaceOverlayView faceOverlay;
    private ProgressBar progressDetect;
    private TextView tvStatus;
    private TextView tvHistoryHeader;
    private TextView tvHistoryList;
    private MaterialButton btnSearchFace;
    private ChipGroup chipGroupEngine;

    private Bitmap currentBitmap;
    private Uri cameraOutputUri;
    private int detectedFaceCount = 0;

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    launchCamera();
                } else {
                    Toast.makeText(this, R.string.camera_permission_denied, Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && cameraOutputUri != null) {
                    handleSelectedImage(cameraOutputUri);
                }
            });

    private final ActivityResultLauncher<String> pickGalleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    handleSelectedImage(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        imagePreview = findViewById(R.id.imagePreview);
        faceOverlay = findViewById(R.id.faceOverlay);
        progressDetect = findViewById(R.id.progressDetect);
        tvStatus = findViewById(R.id.tvStatus);
        tvHistoryHeader = findViewById(R.id.tvHistoryHeader);
        tvHistoryList = findViewById(R.id.tvHistoryList);
        btnSearchFace = findViewById(R.id.btnSearchFace);
        chipGroupEngine = findViewById(R.id.chipGroupEngine);

        MaterialButton btnCamera = findViewById(R.id.btnCamera);
        MaterialButton btnGallery = findViewById(R.id.btnGallery);

        btnCamera.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED) {
                launchCamera();
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            }
        });

        btnGallery.setOnClickListener(v -> pickGalleryLauncher.launch("image/*"));

        faceOverlay.setOnFaceSelectedListener((index, rect) ->
                tvStatus.setText("Yüz #" + (index + 1) + " seçildi. Aramayı başlatabilirsin.")
        );

        btnSearchFace.setOnClickListener(v -> startFaceSearch());

        refreshHistory();
    }

    private void launchCamera() {
        try {
            File photoFile = new File(getCacheDir(), "sherlock_capture.jpg");
            cameraOutputUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    photoFile
            );
            takePictureLauncher.launch(cameraOutputUri);
        } catch (Exception e) {
            Toast.makeText(this, "Kamera başlatılamadı: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void handleSelectedImage(Uri uri) {
        try {
            Bitmap loaded = FaceCropHelper.loadOrientedBitmap(this, uri, 1440);
            if (loaded == null) {
                Toast.makeText(this, "Görsel okunamadı.", Toast.LENGTH_SHORT).show();
                return;
            }
            currentBitmap = loaded;
            imagePreview.setImageBitmap(currentBitmap);
            faceOverlay.clearFaces();
            btnSearchFace.setEnabled(false);
            detectFaces(currentBitmap);
        } catch (IOException e) {
            Toast.makeText(this, "Görsel yüklenemedi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void detectFaces(Bitmap bitmap) {
        progressDetect.setVisibility(View.VISIBLE);
        tvStatus.setText(R.string.status_detecting);

        FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setMinFaceSize(0.08f)
                .build();

        FaceDetector detector = FaceDetection.getClient(options);
        InputImage inputImage = InputImage.fromBitmap(bitmap, 0);

        detector.process(inputImage)
                .addOnSuccessListener(faces -> {
                    progressDetect.setVisibility(View.GONE);
                    List<Rect> rects = new ArrayList<>();
                    for (Face face : faces) {
                        rects.add(face.getBoundingBox());
                    }
                    detectedFaceCount = rects.size();
                    faceOverlay.setFaces(rects, bitmap.getWidth(), bitmap.getHeight());
                    btnSearchFace.setEnabled(true);

                    if (rects.isEmpty()) {
                        tvStatus.setText(R.string.status_no_face);
                    } else if (rects.size() == 1) {
                        tvStatus.setText("1 yüz algılandı ve seçildi. Aramaya hazır.");
                    } else {
                        tvStatus.setText(rects.size() + " yüz algılandı. Aramak istediğin yüze dokun.");
                    }
                })
                .addOnFailureListener(e -> {
                    progressDetect.setVisibility(View.GONE);
                    detectedFaceCount = 0;
                    btnSearchFace.setEnabled(true);
                    tvStatus.setText("Yüz tarama hatası, tüm görselle arama yapılabilir.");
                });
    }

    private void startFaceSearch() {
        if (currentBitmap == null) return;

        Rect selectedRect = faceOverlay.getSelectedBitmapRect();
        Bitmap cropped = FaceCropHelper.cropFaceWithMargin(currentBitmap, selectedRect);

        try {
            File croppedFile = FaceCropHelper.saveTempJpeg(this, cropped, "sherlock_face_query.jpg");
            Uri croppedUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    croppedFile
            );

            int checkedId = chipGroupEngine.getCheckedChipId();
            String engineName = "Google Lens";
            String searchUrl = "https://lens.google.com/";
            if (checkedId == R.id.chipYandex) {
                engineName = "Yandex Görsel";
                searchUrl = "https://yandex.com/images/";
            } else if (checkedId == R.id.chipBing) {
                engineName = "Bing Görsel";
                searchUrl = "https://www.bing.com/visualsearch";
            }

            SearchHistoryManager.addEntry(this, engineName, detectedFaceCount);
            refreshHistory();

            Intent intent = new Intent(this, ResultWebViewActivity.class);
            intent.putExtra(ResultWebViewActivity.EXTRA_SEARCH_URL, searchUrl);
            intent.putExtra(ResultWebViewActivity.EXTRA_ENGINE_NAME, engineName);
            intent.putExtra(ResultWebViewActivity.EXTRA_CROPPED_URI, croppedUri.toString());
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (IOException e) {
            Toast.makeText(this, "Kırpılan yüz kaydedilemedi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshHistory() {
        String history = SearchHistoryManager.getFormattedHistory(this);
        if (history.isEmpty()) {
            tvHistoryHeader.setVisibility(View.GONE);
            tvHistoryList.setVisibility(View.GONE);
        } else {
            tvHistoryHeader.setVisibility(View.VISIBLE);
            tvHistoryList.setVisibility(View.VISIBLE);
            tvHistoryList.setText(history);
        }
    }
}
