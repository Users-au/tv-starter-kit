package au.users.starter.tv;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.qrcode.QRCodeWriter;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class MainActivity extends Activity {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Future<?> request;
    private int generation;
    private LinearLayout panel;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        showStart(null);
    }

    private void showStart(String notice) {
        screen("Sign in on your TV", "Use your phone or computer to connect this TV.");
        if (notice != null) text(notice, 16, 0xfffed7aa);
        button("Show sign-in code", this::start);
    }

    private void start() {
        cancel();
        int current = generation;
        screen("Getting a code", "Contacting your Users.au project.");
        button("Cancel", () -> { cancel(); showStart(null); });
        request = worker.submit(() -> {
            try {
                DeviceSignIn signIn = new DeviceSignIn(BuildConfig.USERSAU_ISSUER, BuildConfig.USERSAU_CLIENT_ID);
                DeviceSignIn.Code code = signIn.start();
                Bitmap qr = code.complete() == null ? null : qrCode(code.complete().toString());
                runOnUiThread(() -> {
                    if (current == generation) showCode(code, qr);
                });
                String profile = signIn.finish(code);
                runOnUiThread(() -> {
                    if (current != generation) return;
                    screen("TV connected", profile);
                    button("Disconnect this TV", () -> { cancel(); showStart(null); });
                });
            } catch (InterruptedException cancelled) {
                Thread.currentThread().interrupt();
            } catch (Exception error) {
                String message = error instanceof java.io.IOException || error instanceof IllegalArgumentException
                    ? error.getMessage() : "Could not finish sign-in. Try again.";
                runOnUiThread(() -> {
                    if (current == generation) showStart(message);
                });
            }
        });
    }

    private void showCode(DeviceSignIn.Code code, Bitmap qr) {
        screen("Connect this TV", "Open " + code.verification() + " and enter this code.");
        TextView shortCode = text(code.text(), 42, Color.WHITE);
        shortCode.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        if (qr != null) {
            ImageView image = new ImageView(this);
            image.setImageBitmap(qr);
            image.setContentDescription("Scan this QR code to open the same verification page on your phone.");
            panel.addView(image, new LinearLayout.LayoutParams(dp(155), dp(155)));
        }
        button("Cancel", () -> { cancel(); showStart(null); });
    }

    private void screen(String heading, String message) {
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setBackgroundColor(0xff16193b);
        panel.setPadding(dp(48), dp(28), dp(48), dp(28));
        setContentView(panel);
        text(heading, 30, Color.WHITE).setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        text(message, 18, 0xffd6dcfa);
    }

    private TextView text(String label, int size, int color) {
        TextView view = new TextView(this);
        view.setText(label);
        view.setTextSize(size);
        view.setGravity(Gravity.CENTER);
        view.setTextColor(color);
        view.setPadding(0, dp(6), 0, dp(6));
        panel.addView(view);
        return view;
    }

    private void button(String label, Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(18);
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(new ColorStateList(
            new int[][] { new int[] { android.R.attr.state_focused }, new int[0] },
            new int[] { 0xff5141cd, 0xff343866 }
        ));
        button.setOnClickListener(view -> action.run());
        panel.addView(button);
        button.requestFocus();
    }

    private Bitmap qrCode(String uri) throws Exception {
        int size = 512;
        var matrix = new QRCodeWriter().encode(uri, BarcodeFormat.QR_CODE, size, size);
        int[] pixels = new int[size * size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                pixels[y * size + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888);
    }

    private int dp(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void cancel() {
        generation++;
        if (request != null) request.cancel(true);
    }

    @Override protected void onDestroy() {
        cancel();
        worker.shutdownNow();
        super.onDestroy();
    }
}
