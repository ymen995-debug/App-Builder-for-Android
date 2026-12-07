package com.sherlock.facesearch;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;

/**
 * Embedded browser for visual/reverse image search engines.
 * Automatically supplies the cropped face file when the search page requests an image upload.
 */
public class ResultWebViewActivity extends AppCompatActivity {

    public static final String EXTRA_SEARCH_URL = "extra_search_url";
    public static final String EXTRA_CROPPED_URI = "extra_cropped_uri";
    public static final String EXTRA_ENGINE_NAME = "extra_engine_name";

    private WebView webView;
    private ProgressBar progressBar;
    private Uri croppedFaceUri;
    private ValueCallback<Uri[]> pendingFileCallback;

    private final ActivityResultLauncher<String[]> filePickerFallback =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (pendingFileCallback != null) {
                    pendingFileCallback.onReceiveValue(uri != null ? new Uri[]{uri} : null);
                    pendingFileCallback = null;
                }
            });

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result_webview);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        progressBar = findViewById(R.id.webProgress);
        webView = findViewById(R.id.webView);

        String url = getIntent().getStringExtra(EXTRA_SEARCH_URL);
        String engineName = getIntent().getStringExtra(EXTRA_ENGINE_NAME);
        String uriStr = getIntent().getStringExtra(EXTRA_CROPPED_URI);
        if (uriStr != null) {
            croppedFaceUri = Uri.parse(uriStr);
        }

        if (engineName != null) {
            toolbar.setTitle(engineName);
        }
        toolbar.setNavigationIcon(android.R.drawable.ic_menu_revert);
        toolbar.setNavigationOnClickListener(v -> finish());

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress < 100) {
                    progressBar.setVisibility(View.VISIBLE);
                    progressBar.setProgress(newProgress);
                } else {
                    progressBar.setVisibility(View.GONE);
                }
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> filePathCallback,
                                             FileChooserParams fileChooserParams) {
                if (croppedFaceUri != null) {
                    filePathCallback.onReceiveValue(new Uri[]{croppedFaceUri});
                    return true;
                }
                pendingFileCallback = filePathCallback;
                filePickerFallback.launch(new String[]{"image/*"});
                return true;
            }
        });

        Toast.makeText(this, R.string.upload_hint, Toast.LENGTH_LONG).show();
        if (url != null) {
            webView.loadUrl(url);
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
