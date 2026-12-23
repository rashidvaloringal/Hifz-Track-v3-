package com.alhalaqah.hifz;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;

@CapacitorPlugin(name = "ReportPrinter")
public class ReportPrinterPlugin extends Plugin {
    private byte[] pendingPdf;
    private static final int W = 595, H = 842, LEFT = 42, RIGHT = 553;

    @PluginMethod
    public void savePdf(PluginCall call) {
        try {
            JSONObject data = call.getObject("report");
            String title = call.getString("title", "Hifz Progress Report");
            if (data == null) { call.reject("Report data is missing"); return; }
            JSONArray lessons = data.optJSONArray("lessons");
            if (lessons == null || lessons.length() == 0) { call.reject("No lesson records to include"); return; }
            pendingPdf = createPdf(data);
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_TITLE, safeFileName(title) + ".pdf");
            startActivityForResult(call, intent, "savePdfResult");
        } catch (Exception e) { call.reject("Could not create report PDF: " + e.getMessage(), e); }
    }

    @ActivityCallback
    private void savePdfResult(PluginCall call, androidx.activity.result.ActivityResult result) {
        if (result == null || result.getResultCode() != android.app.Activity.RESULT_OK || result.getData() == null) {
            pendingPdf = null; JSObject out = new JSObject(); out.put("cancelled", true); call.resolve(out); return;
        }
        Uri uri = result.getData().getData();
        if (uri == null || pendingPdf == null) { call.reject("No destination or PDF data was returned"); return; }
        try (OutputStream out = getContext().getContentResolver().openOutputStream(uri, "w")) {
            if (out == null) throw new IllegalStateException("Cannot open selected destination");
            out.write(pendingPdf); out.flush();
            JSObject response = new JSObject(); response.put("saved", true); response.put("bytes", pendingPdf.length); response.put("uri", uri.toString()); call.resolve(response);
        } catch (Exception e) { call.reject("Could not write PDF: " + e.getMessage(), e); }
        finally { pendingPdf = null; }
    }

    private byte[] createPdf(JSONObject data) throws Exception {
        PdfDocument doc = new PdfDocument();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int pageNo = 0, y = 52;
        PdfDocument.Page page = null;
        Canvas canvas = null;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        try {
            page = newPage(doc, ++pageNo); canvas = page.getCanvas();
            p.setColor(0xff004d3a); p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); p.setTextSize(19);
            draw(canvas, data.optString("institution", "Al-Halaqah"), p, y); y += 27;
            p.setColor(0xff222222); p.setTextSize(15);
            draw(canvas, data.optString("reportTitle", "HIFZ PROGRESS REPORT"), p, y); y += 26;
            p.setTypeface(Typeface.DEFAULT); p.setTextSize(10); p.setColor(0xff555555);
            String[] info = {
                "Student: " + data.optString("studentName", "Student"),
                "Roll: " + data.optString("roll", "-") + "    Class: " + data.optString("className", "-"),
                "Mushaf: " + data.optString("mushaf", "-"),
                "Period: " + data.optString("period", "All Records"),
                "Generated: " + data.optString("generated", "")
            };
            for (String line : info) { draw(canvas, line, p, y); y += 17; }
            y += 12;
            p.setColor(0xff00543f); p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); p.setTextSize(11);
            draw(canvas, "LESSON RECORDS", p, y); y += 20;
            JSONArray lessons = data.optJSONArray("lessons");
            p.setTypeface(Typeface.DEFAULT); p.setColor(0xff222222); p.setTextSize(9);
            for (int i=0; i<lessons.length(); i++) {
                JSONObject lesson = lessons.optJSONObject(i); if (lesson == null) continue;
                String[] lines = {
                    (i+1) + ". " + lesson.optString("date", "") + "  |  " + lesson.optString("categoryName", ""),
                    "Start: " + lesson.optString("started", lesson.optString("fromSurah", "-")),
                    "End: " + lesson.optString("ended", lesson.optString("toSurah", "Not completed")),
                    "Status: " + lesson.optString("status", "")
                };
                if (y + 65 > H - 48) {
                    drawFooter(canvas, pageNo); doc.finishPage(page);
                    page = newPage(doc, ++pageNo); canvas = page.getCanvas(); y = 52;
                }
                Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG); bg.setColor(0xfff5f8f6);
                canvas.drawRoundRect(LEFT, y-12, RIGHT, y+54, 6, 6, bg);
                for (String line : lines) { draw(canvas, line, p, y); y += 14; }
                y += 10;
            }
            JSONObject summary = data.optJSONObject("summary");
            if (summary != null) {
                if (y + 70 > H - 48) { drawFooter(canvas, pageNo); doc.finishPage(page); page = newPage(doc, ++pageNo); canvas = page.getCanvas(); y = 52; }
                p.setColor(0xff00543f); p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); p.setTextSize(11);
                draw(canvas, "SUMMARY", p, y); y += 20;
                p.setTypeface(Typeface.DEFAULT); p.setColor(0xff222222); p.setTextSize(10);
                draw(canvas, "Lessons: " + summary.optInt("lessons") + "   Pages: " + summary.optInt("pages") +
                    "   Ghalat: " + summary.optInt("ghalat") + "   Tajweed: " + summary.optInt("tajweed"), p, y);
                y += 22;
            }
            if (data.optBoolean("teacherSignature", true)) {
                p.setTextSize(9); p.setColor(0xff444444);
                draw(canvas, "Teacher: " + data.optString("teacher", ""), p, y); y += 16;
                draw(canvas, data.optString("department", "Hifz Department"), p, y);
            }
            drawFooter(canvas, pageNo); doc.finishPage(page); page = null;
            doc.writeTo(bytes);
            return bytes.toByteArray();
        } finally {
            if (page != null) { try { doc.finishPage(page); } catch (Exception ignored) {} }
            doc.close();
        }
    }

    private PdfDocument.Page newPage(PdfDocument doc, int number) {
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(W, H, number).create();
        PdfDocument.Page page = doc.startPage(info);
        Paint line = new Paint(Paint.ANTI_ALIAS_FLAG); line.setColor(0xff174f3e); line.setTextSize(8);
        page.getCanvas().drawText("HIFZ TRACK", LEFT, 25, line);
        line.setColor(0xffdddddd); page.getCanvas().drawLine(LEFT, 32, RIGHT, 32, line);
        return page;
    }

    private void draw(Canvas canvas, String value, Paint paint, int y) {
        if (value == null || value.trim().isEmpty()) return;
        canvas.drawText(value, LEFT, y, paint);
    }

    private void drawFooter(Canvas canvas, int number) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setColor(0xff777777); p.setTextSize(8); p.setTextAlign(Paint.Align.CENTER);
        canvas.drawLine(LEFT, H-30, RIGHT, H-30, p); canvas.drawText("Page " + number, W/2f, H-16, p);
    }

    private String safeFileName(String value) {
        String raw = value == null ? "Hifz-Report" : value.trim();
        return raw.replaceAll("[\\\\/:*?\\\"<>|\\p{Cntrl}]", "_").isEmpty() ? "Hifz-Report" : raw.replaceAll("[\\\\/:*?\\\"<>|\\p{Cntrl}]", "_");
    }
}
