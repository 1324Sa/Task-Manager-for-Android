package com.mada.tasks;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.DatePicker;
import android.widget.TimePicker;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int SAVE_PDF = 1;
    private WebView web;
    private String pendingTasks;
    private Uri lastPdf;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) pendingTasks = state.getString("pending");
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#0E1116"));
        web.getSettings().setJavaScriptEnabled(true);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("pending", pendingTasks);
    }

    private void js(final String code) {
        web.post(new Runnable() {
            public void run() { web.evaluateJavascript(code, null); }
        });
    }

    private void toast(final String msg) {
        runOnUiThread(new Runnable() {
            public void run() { Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show(); }
        });
    }

    private class Bridge {
        @JavascriptInterface
        public String load() {
            return getSharedPreferences("tasks", MODE_PRIVATE).getString("list", "[]");
        }

        @JavascriptInterface
        public void save(String json) {
            getSharedPreferences("tasks", MODE_PRIVATE).edit().putString("list", json).apply();
        }

        @JavascriptInterface
        public void pickDate(final String current) {
            runOnUiThread(new Runnable() {
                public void run() {
                    Calendar c = Calendar.getInstance();
                    int y = c.get(Calendar.YEAR), m = c.get(Calendar.MONTH), d = c.get(Calendar.DAY_OF_MONTH);
                    if (current.length() == 10) {
                        y = Integer.parseInt(current.substring(0, 4));
                        m = Integer.parseInt(current.substring(5, 7)) - 1;
                        d = Integer.parseInt(current.substring(8, 10));
                    }
                    new DatePickerDialog(MainActivity.this, new DatePickerDialog.OnDateSetListener() {
                        public void onDateSet(DatePicker v, int yy, int mm, int dd) {
                            js("picked('" + String.format(Locale.US, "%04d-%02d-%02d", yy, mm + 1, dd) + "')");
                        }
                    }, y, m, d).show();
                }
            });
        }

        @JavascriptInterface
        public void pickTime(final String current) {
            runOnUiThread(new Runnable() {
                public void run() {
                    Calendar c = Calendar.getInstance();
                    int h = c.get(Calendar.HOUR_OF_DAY), m = c.get(Calendar.MINUTE);
                    if (current.length() == 5) {
                        h = Integer.parseInt(current.substring(0, 2));
                        m = Integer.parseInt(current.substring(3, 5));
                    }
                    new TimePickerDialog(MainActivity.this, new TimePickerDialog.OnTimeSetListener() {
                        public void onTimeSet(TimePicker v, int hh, int mm) {
                            js("picked('" + String.format(Locale.US, "%02d:%02d", hh, mm) + "')");
                        }
                    }, h, m, false).show();
                }
            });
        }

        @JavascriptInterface
        public void exportPdf(final String json) {
            runOnUiThread(new Runnable() {
                public void run() {
                    pendingTasks = json;
                    Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("application/pdf");
                    i.putExtra(Intent.EXTRA_TITLE, "Tasks_"
                            + new SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(new Date()) + ".pdf");
                    try {
                        startActivityForResult(i, SAVE_PDF);
                    } catch (Exception e) {
                        toast("No file manager found to save the PDF");
                    }
                }
            });
        }

        @JavascriptInterface
        public void openPdf() {
            if (lastPdf == null) return;
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(lastPdf, "application/pdf");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try {
                startActivity(i);
            } catch (Exception e) {
                toast("No PDF viewer installed");
            }
        }

        @JavascriptInterface
        public void sharePdf() {
            if (lastPdf == null) return;
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("application/pdf");
            i.putExtra(Intent.EXTRA_STREAM, lastPdf);
            i.setClipData(ClipData.newRawUri("Tasks", lastPdf));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "Share PDF"));
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != SAVE_PDF || result != RESULT_OK || data == null || pendingTasks == null) return;
        Uri uri = data.getData();
        try {
            OutputStream out = getContentResolver().openOutputStream(uri);
            writePdf(new JSONArray(pendingTasks), out);
            out.close();
            lastPdf = uri;
            js("pdfSaved()");
        } catch (Exception e) {
            toast("Could not create the PDF: " + e.getMessage());
        }
    }

    // A4 in points
    private static final int W = 595, H = 842, M = 32;
    private static final int[] COLS = {30, 236, 90, 80, 95};
    private static final String[] HEADS = {"#", "Task", "Date", "Time", "Period"};

    private static StaticLayout cell(String s, TextPaint p, int width) {
        return new StaticLayout(s, p, width - 10, Layout.Alignment.ALIGN_NORMAL, 1f, 0f, false);
    }

    private static final class Row {
        StaticLayout[] cells;
        int height;
    }

    private void writePdf(JSONArray tasks, OutputStream out) throws JSONException, java.io.IOException {
        TextPaint body = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        body.setTextSize(10.5f);
        body.setColor(Color.rgb(25, 30, 38));
        TextPaint head = new TextPaint(body);
        head.setColor(Color.WHITE);
        head.setTypeface(Typeface.DEFAULT_BOLD);

        // Lay out every row first, so the page count is known
        List<List<Row>> pages = new ArrayList<List<Row>>();
        List<Row> page = new ArrayList<Row>();
        int top = M + 62 + 24, y = top, bottom = H - M - 20;
        for (int n = 0; n < tasks.length(); n++) {
            JSONObject t = tasks.getJSONObject(n);
            String[] v = {String.valueOf(n + 1), t.getString("name"), t.getString("date"),
                    t.getString("timeText"), t.getString("period")};
            Row r = new Row();
            r.cells = new StaticLayout[v.length];
            int h = 0;
            for (int c = 0; c < v.length; c++) {
                r.cells[c] = cell(v[c], body, COLS[c]);
                h = Math.max(h, r.cells[c].getHeight());
            }
            r.height = h + 12;
            if (y + r.height > bottom && !page.isEmpty()) {
                pages.add(page);
                page = new ArrayList<Row>();
                y = top;
            }
            page.add(r);
            y += r.height;
        }
        pages.add(page);

        PdfDocument doc = new PdfDocument();
        Paint fill = new Paint();
        TextPaint title = new TextPaint(head);
        title.setTextSize(20);
        title.setColor(Color.rgb(25, 30, 38));
        TextPaint small = new TextPaint(body);
        small.setTextSize(9.5f);
        small.setColor(Color.rgb(100, 110, 125));
        String made = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());

        int index = 0;
        for (int p = 0; p < pages.size(); p++) {
            PdfDocument.Page pg = doc.startPage(new PdfDocument.PageInfo.Builder(W, H, p + 1).create());
            Canvas c = pg.getCanvas();
            c.drawText("Task List", M, M + 20, title);
            c.drawText("Number of tasks: " + tasks.length(), M, M + 40, body);
            c.drawText("Created: " + made, M, M + 54, small);

            int ry = M + 62;
            fill.setColor(Color.rgb(31, 41, 55));
            c.drawRect(M, ry, W - M, ry + 24, fill);
            int x = M;
            for (int k = 0; k < HEADS.length; k++) {
                c.drawText(HEADS[k], x + 5, ry + 16, head);
                x += COLS[k];
            }
            ry += 24;
            for (Row r : pages.get(p)) {
                if (index++ % 2 == 1) {
                    fill.setColor(Color.rgb(241, 244, 248));
                    c.drawRect(M, ry, W - M, ry + r.height, fill);
                }
                x = M;
                for (int k = 0; k < COLS.length; k++) {
                    c.save();
                    c.translate(x + 5, ry + 6);
                    r.cells[k].draw(c);
                    c.restore();
                    x += COLS[k];
                }
                ry += r.height;
                fill.setColor(Color.rgb(205, 212, 222));
                c.drawRect(M, ry - 0.6f, W - M, ry, fill);
            }
            c.drawText("Page " + (p + 1) + " of " + pages.size(), W - M - 60, H - M, small);
            doc.finishPage(pg);
        }
        doc.writeTo(out);
        doc.close();
    }
}
