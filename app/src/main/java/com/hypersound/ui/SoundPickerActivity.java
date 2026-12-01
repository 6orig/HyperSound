package com.hypersound.ui;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

/** Stub picker — main picker is handled via ACTION_GET_CONTENT in MainActivity. */
public class SoundPickerActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        finish();
    }
}
