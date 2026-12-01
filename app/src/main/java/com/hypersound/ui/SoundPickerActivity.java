package com.hypersound.ui;

import android.app.Activity;
import android.os.Bundle;

/** Stub picker — main picker is handled via ACTION_GET_CONTENT in MainActivity. */
public class SoundPickerActivity extends Activity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        finish();
    }
}
