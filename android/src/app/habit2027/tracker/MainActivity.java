package app.habit2027.tracker;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * The whole app is one screen: a WebView that shows assets/index.html.
 * This class gives that page what a phone app needs: storage, backup files,
 * printing and the Back button. The app has no internet permission.
 */
public class MainActivity extends Activity {
    private static final int SAVE_BACKUP = 1;
    private static final int OPEN_BACKUP = 2;
    private static final int MAX_BACKUP_BYTES = 1000000;

    private WebView web;
    private boolean pageReady;
    private String backupToWrite;     // waiting for the user to choose where to save it
    private String backupToRestore;   // read from a file, waiting for the page

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) backupToWrite = state.getString("backup");

        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return true;          // never leave the app's own page
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                pageReady = true;
                sendRestoreToPage();
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("backup", backupToWrite);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pageReady) web.evaluateJavascript("window.onResume()", null);
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.onBack()", new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String handled) {
                if (!"true".equals(handled)) finish();
            }
        });
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        try {
            if (request == SAVE_BACKUP && backupToWrite != null) {
                try (OutputStream out = getContentResolver().openOutputStream(data.getData(), "wt")) {
                    out.write(backupToWrite.getBytes("UTF-8"));
                }
                backupToWrite = null;
                toast("Backup saved");
            } else if (request == OPEN_BACKUP) {
                try (InputStream in = getContentResolver().openInputStream(data.getData())) {
                    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                    byte[] buffer = new byte[8192];
                    for (int n; (n = in.read(buffer)) != -1; ) {
                        bytes.write(buffer, 0, n);
                        if (bytes.size() > MAX_BACKUP_BYTES) break;   // far bigger than any backup
                    }
                    backupToRestore = bytes.toString("UTF-8");
                }
                sendRestoreToPage();
            }
        } catch (Exception e) {
            toast("That did not work. Please try again.");
        }
    }

    private void sendRestoreToPage() {
        if (!pageReady || backupToRestore == null) return;
        web.evaluateJavascript("window.onBackupLoaded(" + JSONObject.quote(backupToRestore) + ")", null);
        backupToRestore = null;
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void openPicker(final Intent intent, final int request) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    startActivityForResult(intent, request);
                } catch (ActivityNotFoundException e) {
                    toast("This phone has no file picker.");
                }
            }
        });
    }

    /** Functions the page can call as Android.something(). */
    public class Bridge {
        private SharedPreferences store() {
            return getSharedPreferences("habits", Context.MODE_PRIVATE);
        }

        @JavascriptInterface
        public String load() {
            return store().getString("data", "");
        }

        @JavascriptInterface
        public boolean save(String json) {
            return store().edit().putString("data", json).commit();
        }

        @JavascriptInterface
        public void backup(String json) {
            backupToWrite = json;
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "habit-tracker-2027-backup.json");
            openPicker(intent, SAVE_BACKUP);
        }

        @JavascriptInterface
        public void restore() {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");     // some file apps do not label .json files
            openPicker(intent, OPEN_BACKUP);
        }

        @JavascriptInterface
        public void print(final String title) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    PrintManager printer = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                    PrintAttributes a4 = new PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                            .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
                            .build();
                    printer.print(title, web.createPrintDocumentAdapter(title), a4);
                }
            });
        }
    }
}
