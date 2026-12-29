package dev.gtech.shockindex;

import android.app.AlertDialog;
import android.media.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.Locale;

class Cpr implements Runnable {
  Main a;
  LinearLayout page;
  TextView heading, guide;
  String adult;
  TextView clock, next, log, med;
  EditText drug;
  Button start, pause, adrenaline, other;
  ToneGenerator sound, alert;
  int stage;
  long total, origin, previous, last = -1;
  boolean active, visible;
  Handler handler = new Handler(Looper.getMainLooper());

  Cpr(Main a, LinearLayout body) {
    this.a = a;
    page = a.box(body, false);
    LinearLayout card = a.box(page, false);
    a.bg(card, a.navy);
    heading = a.label(card, "ADULT CPR   /   ELAPSED TIME", 14, 0xff90e7d7);
    clock = a.label(card, "", 36, a.white);
    next = a.label(card, "", 18, 0xff90e7d7);
    LinearLayout row = a.box(page, true);
    start =
        a.button(
            row,
            "Start",
            a.teal,
            v -> {
              origin = now();
              active = true;
              run();
            });
    pause =
        a.button(
            row,
            "Pause",
            a.navy,
            v -> {
              total = value();
              active = false;
              run();
            });
    a.button(
        row,
        "Stop",
        0xffa63746,
        v ->
            new AlertDialog.Builder(a)
                .setMessage("Stop and reset CPR? This clears the medication log.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                    "Reset",
                    (d, i) -> {
                      active = false;
                      total = previous = 0;
                      last = -1;
                      log.setText("");
                      drug.setText("");
                      run();
                    })
                .show());
    a.label(
        page,
        "Two-minute beep = cycle boundary only. Keep this app open and media volume audible. Follow"
            + " your local resuscitation protocol.",
        14,
        a.muted);
    a.button(page, "Test beep", a.muted, v -> beep());
    a.label(page, "Medication log", 19, a.navy);
    med = a.label(page, "", 16, a.teal);
    adrenaline =
        a.button(
            page,
            "Log adrenaline given",
            a.teal,
            v ->
                new AlertDialog.Builder(a)
                    .setMessage("Record an adrenaline dose already given now?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton(
                        "Record",
                        (d, i) -> {
                          last = now();
                          record("Adrenaline");
                          run();
                        })
                    .show());
    guide =
        a.label(
            page,
            "U.S. adult cardiac arrest • Epinephrine (adrenaline) every 3–5 min once indicated."
                + " Pause does not pause dose timing. For VF/pulseless VT refractory to shocks,"
                + " consider amiodarone OR lidocaine per ACLS. No scheduled antiarrhythmic alerts.",
            14,
            a.muted);
    adult = guide.getText().toString();
    LinearLayout drugs = a.box(page, true);
    for (String name : new String[] {"Amiodarone", "Lidocaine"}) {
      a.button(drugs, name, a.muted, v -> drug.setText(name + " "));
    }
    drug = a.field(page, "Other medication given • name and dose", "", 1);
    other =
        a.button(
            page,
            "Log medication",
            a.navy,
            v -> {
              String s = drug.getText().toString().trim();
              if (s.isEmpty()) {
                drug.setError("Enter medication");
                return;
              }
              record(s);
              drug.setText("");
            });
    log = a.label(page, "", 15, a.navy);
    run();
  }

  void record(String name) {
    log.setText(fmt(value() / 1000) + "   " + name + "\n" + log.getText());
  }

  long now() {
    return SystemClock.elapsedRealtime();
  }

  long value() {
    return total + (active ? now() - origin : 0);
  }

  String fmt(long s) {
    return String.format(Locale.US, "%02d:%02d", s / 60, s % 60);
  }

  void beep() {
    try {
      if (sound == null) sound = new ToneGenerator(AudioManager.STREAM_MUSIC, 95);
      if (!sound.startTone(ToneGenerator.TONE_PROP_BEEP2, 600)) throw new IllegalStateException();
    } catch (RuntimeException e) {
      Toast.makeText(a, "Audio unavailable", Toast.LENGTH_LONG).show();
    }
  }

  void visible(boolean show) {
    visible = show;
    previous = value();
    run();
    if (!show && alert != null) {
      alert.release();
      alert = null;
    }
    if (!show && sound != null) {
      sound.release();
      sound = null;
    }
  }

  public void run() {
    handler.removeCallbacks(this);
    long t = value();
    if (active && visible && Cycle.crossed(previous, t)) beep();
    previous = t;
    if (active) a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    else a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    clock.setText(fmt(t / 1000));
    next.setText(
        "Cycle "
            + (1 + t / Cycle.LENGTH)
            + "   •   "
            + Cycle.remaining(t) / 60
            + String.format(Locale.US, ":%02d", Cycle.remaining(t) % 60)
            + " left");
    start.setText(total > 0 ? "Resume" : "Start");
    start.setEnabled(!active);
    pause.setEnabled(active);
    adrenaline.setEnabled(active);
    other.setEnabled(active);
    long age = now() - last;
    int current = last < 0 ? 0 : Cycle.review(age);
    if (current > stage && visible) {
      try {
        if (alert == null) alert = new ToneGenerator(AudioManager.STREAM_MUSIC, 95);
        alert.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1000);
      } catch (RuntimeException ex) {
        Toast.makeText(a, "Audio unavailable", Toast.LENGTH_LONG).show();
      }
    }
    stage = current;
    a.banner.setVisibility(current == 0 ? View.GONE : View.VISIBLE);
    if (current > 0)
      a.banner.setText("Review epinephrine • " + fmt(age / 1000) + " since logged dose");
    String reminder =
        Cycle.review(age) == 0
            ? ""
            : Cycle.review(age) == 1
                ? "\n3–5 min • Review protocol now"
                : "\n5+ min • Review protocol now";
    med.setText(
        last < 0
            ? "No adrenaline logged"
            : "Since adrenaline   " + fmt(age / 1000) + "   •   real time" + reminder);
    med.setTextColor(last >= 0 && age >= 180000 ? 0xffa63746 : a.teal);
    if (visible && (active || last >= 0)) handler.postDelayed(this, 100);
  }
}
