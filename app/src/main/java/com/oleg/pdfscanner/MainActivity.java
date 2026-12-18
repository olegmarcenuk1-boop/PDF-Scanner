package com.oleg.pdfscanner;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.ClipData;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.Gravity;
import android.widget.*;
import java.util.ArrayList;
import java.io.OutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {

    private static final int CAMERA = 101;
    private static final int GALLERY = 102;
    private static final int SAVE_PDF = 103;

    private final ArrayList<Bitmap> pages = new ArrayList<>();
    private LinearLayout preview;
    private TextView counter;
    private Uri savedPdf;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 40, 30, 30);
        layout.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("PDF Сканер");
        title.setTextSize(30);
        title.setTextColor(Color.BLACK);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        counter = new TextView(this);
        counter.setTextSize(18);
        counter.setTextColor(Color.BLACK);
        counter.setGravity(Gravity.CENTER);
        layout.addView(counter);

        addButton(layout, "Сканировать документ", () -> {
            try {
                Intent intent = new Intent(
                    MediaStore.ACTION_IMAGE_CAPTURE);
                startActivityForResult(intent, CAMERA);
            } catch (Exception e) {
                message("Не удалось открыть камеру");
            }
        });

        addButton(layout, "Выбрать из галереи", () -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(intent, GALLERY);
        });

        addButton(layout, "Сохранить PDF", () -> {
            if (pages.isEmpty()) {
                message("Сначала добавьте фотографии");
                return;
            }

            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_TITLE,
                "Document_" + System.currentTimeMillis() + ".pdf");
            startActivityForResult(intent, SAVE_PDF);
        });

        addButton(layout, "Отправить PDF", () -> {
            if (savedPdf == null) {
                message("Сначала сохраните PDF");
                return;
            }

            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM, savedPdf);
            intent.setClipData(
                ClipData.newRawUri("PDF", savedPdf));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            startActivity(Intent.createChooser(
                intent, "Отправить документ"));
        });

        addButton(layout, "Очистить страницы", () -> {
            pages.clear();
            savedPdf = null;
            refresh();
        });

        ScrollView scroll = new ScrollView(this);
        preview = new LinearLayout(this);
        preview.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(preview);

        layout.addView(scroll,
            new LinearLayout.LayoutParams(-1, 0, 1));

        setContentView(layout);
        refresh();
    }

    private void addButton(
        LinearLayout layout, String text, Runnable action) {

        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(16);
        button.setOnClickListener(v -> action.run());
        layout.addView(button);
    }

    private void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private void refresh() {
        counter.setText("Страниц: " + pages.size());
        preview.removeAllViews();

        for (int i = 0; i < pages.size(); i++) {

            TextView label = new TextView(this);
            label.setText("Страница " + (i + 1));
            label.setTextColor(Color.BLACK);
            label.setGravity(Gravity.CENTER);
            preview.addView(label);

            ImageView image = new ImageView(this);
            image.setImageBitmap(pages.get(i));
            image.setAdjustViewBounds(true);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);

            preview.addView(image,
                new LinearLayout.LayoutParams(-1, 500));
        }
    }

    private void addImage(Uri uri) {
        try {
            BitmapFactory.Options options =
                new BitmapFactory.Options();

            options.inJustDecodeBounds = true;

            try (InputStream input =
                getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(input, null, options);
            }

            options.inSampleSize = 1;

            while (options.outWidth / options.inSampleSize > 2000
                || options.outHeight / options.inSampleSize > 2000) {
                options.inSampleSize *= 2;
            }

            options.inJustDecodeBounds = false;

            try (InputStream input =
                getContentResolver().openInputStream(uri)) {

                Bitmap bitmap = BitmapFactory.decodeStream(
                    input, null, options);

                if (bitmap != null) {
                    pages.add(bitmap);
                    savedPdf = null;
                }
            }

        } catch (Exception e) {
            message("Ошибка загрузки изображения");
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) {
            return;
        }

        if (requestCode == CAMERA) {
            Bundle extras = data.getExtras();

            if (extras != null) {
                Bitmap bitmap = (Bitmap) extras.get("data");

                if (bitmap != null) {
                    pages.add(bitmap);
                    savedPdf = null;
                }
            }

            refresh();
        }

        if (requestCode == GALLERY) {

            if (data.getClipData() != null) {

                ClipData images = data.getClipData();

                for (int i = 0; i < images.getItemCount(); i++) {
                    addImage(images.getItemAt(i).getUri());
                }

            } else if (data.getData() != null) {
                addImage(data.getData());
            }

            refresh();
        }

        if (requestCode == SAVE_PDF && data.getData() != null) {
            createPdf(data.getData());
        }
    }

    private void createPdf(Uri uri) {

        PdfDocument document = new PdfDocument();

        try {

            for (int i = 0; i < pages.size(); i++) {

                Bitmap bitmap = pages.get(i);

                PdfDocument.PageInfo info =
                    new PdfDocument.PageInfo.Builder(
                        595, 842, i + 1).create();

                PdfDocument.Page page =
                    document.startPage(info);

                Canvas canvas = page.getCanvas();
                canvas.drawColor(Color.WHITE);

                float scale = Math.min(
                    575f / bitmap.getWidth(),
                    822f / bitmap.getHeight());

                float width = bitmap.getWidth() * scale;
                float height = bitmap.getHeight() * scale;

                float left = (595 - width) / 2;
                float top = (842 - height) / 2;

                RectF rect = new RectF(
                    left, top, left + width, top + height);

                canvas.drawBitmap(bitmap, null, rect, null);

                document.finishPage(page);
            }

            try (OutputStream output =
                getContentResolver().openOutputStream(uri)) {

                if (output == null) {
                    throw new java.io.IOException();
                }

                document.writeTo(output);
            }

            savedPdf = uri;
            message("PDF успешно сохранён");

        } catch (Exception e) {
            message("Ошибка сохранения PDF");
        } finally {
            document.close();
        }
    }
}
