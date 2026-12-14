package com.oleg.pdfscanner;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 60, 40, 40);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("PDF Сканер");
        title.setTextSize(32);
        title.setTextColor(Color.BLACK);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        Button scan = new Button(this);
        scan.setText("Сканировать документ");
        layout.addView(scan);

        Button gallery = new Button(this);
        gallery.setText("Выбрать из галереи");
        layout.addView(gallery);

        Button save = new Button(this);
        save.setText("Сохранить PDF");
        layout.addView(save);

        Button share = new Button(this);
        share.setText("Отправить PDF");
        layout.addView(share);

        setContentView(layout);
    }
}
