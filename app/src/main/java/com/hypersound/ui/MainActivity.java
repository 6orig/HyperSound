package com.hypersound.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.slider.Slider;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.color.DynamicColors;

import com.hypersound.xposed.R;
import com.hypersound.service.FloatingBarService;
import com.hypersound.util.AnimationHelper;
import com.hypersound.util.PrefsProvider;
import com.hypersound.xposed.SoundEvent;

import java.util.Arrays;
import java.util.List;

/** Material You main screen — every click triggers an animation. */
public class MainActivity extends AppCompatActivity {

    private SharedPreferences prefs;
    private RecyclerView recycler;
    private List<SoundEvent> events = Arrays.asList(SoundEvent.values());
    private SoundEvent pendingPick;

    private static final int REQ_PICK = 1001;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            DynamicColors.applyToActivityIfAvailable(this);
        } catch (Throwable ignored) {}
        try {
            initUi();
        } catch (Throwable t) {
            showError(t);
        }
    }

    private void initUi() {
        setContentView(R.layout.activity_main);
        prefs = PrefsProvider.get(this);

        recycler = findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(new Adapter());
        AnimationHelper.springIn(recycler);

        findViewById(R.id.fabBar).setOnClickListener(v -> {
            AnimationHelper.bounce(v);
            if (!Settings.canDrawOverlays(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            } else {
                startService(new Intent(this, FloatingBarService.class));
            }
        });
    }

    private void showError(Throwable t) {
        try {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("HyperSound error")
                    .setMessage(android.util.Log.getStackTraceString(t))
                    .setPositiveButton("OK", (d, w) -> finish())
                    .setCancelable(false)
                    .show();
        } catch (Throwable ignored) {}
    }

    private void preview(String path) {
        if (path == null || path.isEmpty()) return;
        try {
            MediaPlayer mp = new MediaPlayer();
            mp.setDataSource(this, Uri.parse(path));
            mp.prepare();
            mp.start();
            mp.setOnCompletionListener(MediaPlayer::release);
        } catch (Throwable ignored) {}
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        @Override public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_sound, parent, false);
            return new VH(v);
        }

        @Override public void onBindViewHolder(VH h, int pos) {
            SoundEvent ev = events.get(pos);
            h.title.setText(ev.title);
            h.subtitle.setText(ev.desc + "\n" + (prefs.getString(ev.name() + "_path", "System default")));
            h.enabled.setChecked(prefs.getBoolean(ev.name() + "_enabled", false));
            h.volume.setValue(prefs.getFloat(ev.name() + "_vol", 1.0f));

            h.enabled.setOnCheckedChangeListener((b, on) -> {
                AnimationHelper.bounce(b);
                prefs.edit().putBoolean(ev.name() + "_enabled", on).apply();
            });
            h.pick.setOnClickListener(v -> {
                AnimationHelper.bounce(v);
                pendingPick = ev;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("audio/*");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(Intent.createChooser(i, "Pick sound"), REQ_PICK);
            });
            h.preview.setOnClickListener(v -> {
                AnimationHelper.pulse(v);
                preview(prefs.getString(ev.name() + "_path", null));
            });
            h.volume.addOnChangeListener((s, val, fromUser) -> {
                if (fromUser) prefs.edit().putFloat(ev.name() + "_vol", val).apply();
            });
            h.itemView.setOnClickListener(v -> AnimationHelper.bounce(v));
        }

        @Override public int getItemCount() { return events.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView title, subtitle;
            SwitchMaterial enabled;
            MaterialButton pick, preview;
            Slider volume;
            VH(View v) {
                super(v);
                title = v.findViewById(R.id.title);
                subtitle = v.findViewById(R.id.subtitle);
                enabled = v.findViewById(R.id.enabled);
                pick = v.findViewById(R.id.pick);
                preview = v.findViewById(R.id.preview);
                volume = v.findViewById(R.id.volume);
            }
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_PICK && res == RESULT_OK && data != null && pendingPick != null) {
            Uri uri = data.getData();
            if (uri != null) {
                prefs.edit().putString(pendingPick.name() + "_path", uri.toString()).apply();
                prefs.edit().putBoolean(pendingPick.name() + "_enabled", true).apply();
                recycler.getAdapter().notifyDataSetChanged();
                AnimationHelper.springIn(recycler);
            }
        }
    }
}
