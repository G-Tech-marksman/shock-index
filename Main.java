package dev.gtech.shockindex;

import android.content.ClipboardManager;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.Locale;

public class Main extends Activity {
  int navy = 0xff103548, teal = 0xff006e65, muted = 0xff476273, white = -1;

  int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  LinearLayout box(LinearLayout parent, boolean row) {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(row ? 0 : 1);
    if (parent != null) add(parent, l);
    return l;
  }

  void add(LinearLayout l, View v) {
    boolean row = l.getOrientation() == 0;
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(row ? 0 : -1, -2, row ? 1 : 0);
    p.setMargins(dp(3), dp(4), dp(3), dp(4));
    l.addView(v, p);
  }

  void bg(View v, int color) {
    GradientDrawable g = new GradientDrawable();
    g.setCornerRadius(dp(15));
    g.setColor(color);
    v.setBackground(g);
    v.setPadding(dp(10), dp(12), dp(10), dp(12));
  }

  TextView label(LinearLayout l, String s, int size, int color) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(size);
    t.setTextColor(color);
    if (size >= 18) t.setTypeface(Typeface.DEFAULT_BOLD);
    add(l, t);
    return t;
  }

  Button button(LinearLayout l, String s, int c, View.OnClickListener click) {
    Button b = new Button(this);
    b.setAllCaps(false);
    b.setText(s);
    b.setTextColor(white);
    b.setTextSize(14);
    bg(b, c);
    b.setOnClickListener(click);
    add(l, b);
    return b;
  }

  EditText field(LinearLayout l, String name, String value, int type) {
    label(l, name, 14, muted);
    EditText e = new EditText(this);
    e.setSingleLine();
    e.setInputType(type);
    e.setTextSize(type == 2 ? 26 : 16);
    e.setTextColor(navy);
    e.setText(value);
    e.setSaveEnabled(false);
    e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
    bg(e, white);
    add(l, e);
    return e;
  }

  EditText hr, sbp;
  TextView number, risk, time, status;
  Meter meter;
  long started, elapsed;
  boolean running;
  Button start, pause;
  LinearLayout calc, updates;
  Cpr cpr;
  TextView banner;
  ScrollView scroll;

  int profile;
  String[] groups = {
    "Adult", "Child 1–3 yr", "Child 4–6 yr", "Child 7–12 yr", "Teen 13–16 yr", "Baby <1 yr"
  };
  LinearLayout selector;
  Button[] modes = new Button[3];
  TextView heading, note;
  String adultNote;

  void choose(int id) {
    if (id != profile && (cpr.active || cpr.total > 0 || cpr.last >= 0)) {
      Toast.makeText(this, "Stop and reset CPR before changing patients", Toast.LENGTH_LONG).show();
      return;
    }
    if (id != profile) {
      hr.setText("");
      sbp.setText("");
      cpr.drug.setText("");
    }
    profile = id;
    int selected = id == 0 ? 0 : id == 5 ? 2 : 1;
    for (int j = 0; j < 3; j++) {
      bg(modes[j], j == selected ? teal : muted);
      modes[j].setText((j == selected ? "✓ " : "") + new String[] {"Adult", "Child", "Baby"}[j]);
    }
    heading.setText(groups[id] + "   /   HR ÷ SBP");
    cpr.heading.setText(groups[id] + "   /   CPR");
    cpr.guide.setText(
        id == 0
            ? cpr.adult
            : "Pediatric arrest • Follow PALS and weight-based dosing. Review epinephrine every 3–5"
                  + " min once indicated. Pause does not pause dose timing. Excludes neonatal"
                  + " resuscitation at birth.");
    note.setText(
        id == 0
            ? adultNote
            : "Pediatric SI • "
                + (Score.cutoff(id) > 0
                    ? "Trauma screening only. A value above " + Score.cutoff(id) + " is flagged."
                    : "No risk cutoff applied for this age.")
                + " SI cannot exclude shock. Seek emergency help for suspected shock.");
    meter.setVisibility(id == 0 || Score.cutoff(id) > 0 ? 0 : 8);
    calculate();
  }

  LinearLayout about;

  void openPage(String url) {
    try {
      startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
    } catch (ActivityNotFoundException e) {
      Toast.makeText(this, "No browser available", Toast.LENGTH_SHORT).show();
    }
  }

  private static final String APK_LINK = "https://raw.githubusercontent.com/G-Tech-marksman/shock-index/main/ShockIndex.apk";
  private LinearLayout sharePage;

  private void shareLink(String channel) {
    String text = "Download Shock Index for Android\n" + APK_LINK;
    Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text);
    try {
      if (channel.equals("SMS")) {
        startActivity(new Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:"))
            .putExtra("sms_body", text));
      } else if (channel.equals("Facebook")) {
        openPage("https://www.facebook.com/sharer/sharer.php?u=" + android.net.Uri.encode(APK_LINK));
      } else {
        startActivity(new Intent(send).setPackage("com.whatsapp"));
      }
    } catch (ActivityNotFoundException ex) {
      startActivity(Intent.createChooser(send, "Share APK link"));
    }
  }

  private void createSharePage(LinearLayout body) {
    sharePage = box(body, false);
    LinearLayout card = box(sharePage, false);
    bg(card, white);
    label(card, "Download Shock Index", 21, navy).setGravity(Gravity.CENTER);
    ImageView qr = new ImageView(this);
    qr.setImageResource(getResources().getIdentifier("download_qr", "drawable", getPackageName()));
    qr.setScaleType(ImageView.ScaleType.FIT_CENTER);
    qr.setContentDescription("QR code for the latest Shock Index APK");
    card.addView(qr, -1, dp(240));
    label(card, "Scan with another phone to download the latest Android APK from GitHub.", 15, muted)
        .setGravity(Gravity.CENTER);
    label(sharePage, "Share the download link", 18, navy);
    LinearLayout social = box(sharePage, true);
    button(social, "WhatsApp", teal, v -> shareLink("WhatsApp"));
    button(social, "Facebook", 0xff2258ac, v -> shareLink("Facebook"));
    LinearLayout actions = box(sharePage, true);
    button(actions, "SMS", navy, v -> shareLink("SMS"));
    button(actions, "Copy APK link", navy, v -> {
      ClipboardManager clip = getSystemService(ClipboardManager.class);
      clip.setPrimaryClip(ClipData.newPlainText("Shock Index APK", APK_LINK));
      if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, "Link copied", Toast.LENGTH_SHORT).show();
    });
  }

  void aboutPage(LinearLayout body) {
    about = box(body, false);
    LinearLayout card = box(about, false);
    bg(card, white);
    label(card, "About Shock Index", 23, navy);
    label(card, "Version " + version, 16, teal);
    label(card, "Calculate shock index, time CPR cycles and record medication events. This educational prototype has not been clinically validated.", 15, muted);
    LinearLayout profile = box(about, false);
    bg(profile, navy);
    label(profile, "COMPANY", 13, 0xff90e7d7);
    label(profile, "G Tech IT solutions", 22, white);
    button(profile, "Visit G-Tech.Tech", teal, v -> openPage("https://G-Tech.Tech"));
    button(about, "Project on GitHub", navy, v -> openPage(Updater.REPO));
  }

  void show(int tab) {
    sharePage.setVisibility(tab == 4 ? 0 : 8);
    about.setVisibility(tab == 3 ? 0 : 8);
    selector.setVisibility(tab >= 2 ? 8 : 0);
    calc.setVisibility(tab == 0 ? 0 : 8);
    updates.setVisibility(tab == 2 ? 0 : 8);
    cpr.page.setVisibility(tab == 1 ? 0 : 8);
    scroll.scrollTo(0, 0);
    ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
        .hideSoftInputFromWindow(calc.getWindowToken(), 0);
  }

  private String version;

  public void onCreate(Bundle state) {
    super.onCreate(state);
    try {
      version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
    } catch (android.content.pm.PackageManager.NameNotFoundException e) {
      version = "unknown";
    }
    getWindow().setStatusBarColor(navy);
    LinearLayout root = box(null, false);
    root.setBackgroundColor(0xffedf4f6);
    setContentView(root);
    TextView title = label(root, "∿   Shock Index   v" + version, 22, white);
    bg(title, navy);
    LinearLayout tabs = box(root, true);
    button(tabs, "Calculator", teal, v -> show(0));
    button(tabs, "CPR", 0xffa63746, v -> show(1));
    for (int i = 0; i < tabs.getChildCount(); i++) {
      Button item = (Button) tabs.getChildAt(i);
      item.setPadding(dp(1), dp(8), dp(1), dp(8));
      item.setAutoSizeTextTypeUniformWithConfiguration(10, 14, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
      item.setMaxLines(1);
    }
    selector = box(root, true);
    modes[0] = button(selector, "Adult", teal, v -> choose(0));
    modes[1] =
        button(
            selector,
            "Child",
            muted,
            v ->
                new AlertDialog.Builder(this)
                    .setTitle("Age in years")
                    .setItems(new String[] {"1–3", "4–6", "7–12", "13–16"}, (d, i) -> choose(i + 1))
                    .show());
    modes[2] = button(selector, "Baby", muted, v -> choose(5));
    banner = label(root, "", 15, white);
    bg(banner, 0xffa63746);
    banner.setOnClickListener(v -> show(1));
    scroll = new ScrollView(this);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
    LinearLayout footer = box(root, true);
    button(footer, "Updates", navy, v -> show(2));
    button(footer, "Download QR", teal, v -> show(4));
    button(footer, "About", navy, v -> show(3));
    LinearLayout body = box(null, false);
    scroll.addView(body);
    body.setPadding(dp(8), 0, dp(8), dp(20));
    calc = box(body, false);
    updates = box(body, false);
    aboutPage(body);
    createSharePage(body);
    LinearLayout inputs = box(calc, true);
    hr = field(box(inputs, false), "HR  ·  bpm", "", 2);
    sbp = field(box(inputs, false), "SBP  ·  mmHg", "", 2);
    for (EditText e : new EditText[] {hr, sbp}) {
      e.setHint("—");
      e.setFilters(new InputFilter[] {new InputFilter.LengthFilter(3)});
      e.addTextChangedListener(
          new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

            public void onTextChanged(CharSequence s, int a, int b, int c) {}

            public void afterTextChanged(Editable s) {
              calculate();
            }
          });
    }
    LinearLayout card = box(calc, false);
    bg(card, navy);
    heading = label(card, "ADULT SI    /    HR ÷ SBP", 13, 0xff90e7d7);
    number = label(card, "—", 40, white);
    risk = label(card, "Enter both readings", 18, white);
    risk.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    meter = new Meter();
    card.addView(meter, -1, dp(55));
    button(
        calc,
        "Clear readings",
        muted,
        v -> {
          hr.setText("");
          sbp.setText("");
          hr.requestFocus();
        });
    LinearLayout watch = box(calc, false);
    bg(watch, white);
    label(watch, "Stopwatch", 15, muted);
    time = label(watch, "00:00.0", 32, navy);
    time.setTypeface(Typeface.MONOSPACE);
    time.setGravity(Gravity.CENTER);
    LinearLayout controls = box(watch, true);
    start =
        button(
            controls,
            "Start",
            teal,
            v -> {
              started = SystemClock.elapsedRealtime();
              running = true;
              tick.run();
            });
    pause =
        button(
            controls,
            "Pause",
            navy,
            v -> {
              elapsed += SystemClock.elapsedRealtime() - started;
              running = false;
              tick.run();
            });
    button(
        controls,
        "Stop",
        0xffa63746,
        v -> {
          running = false;
          elapsed = 0;
          tick.run();
        });
    note =
        label(
            calc,
            "Adults only • Watch from 0.70, higher risk from 0.90. A low SI cannot rule out shock."
                + " Check vital signs, symptoms and trends. Seek emergency help for suspected"
                + " shock.",
            14,
            muted);
    cpr = new Cpr(this, body);
    adultNote = note.getText().toString();
    choose(state == null ? 0 : state.getInt("profile"));
    settings();
    show(0);
    if (state != null) {
      started = state.getLong("start");
      elapsed = state.getLong("elapsed");
      running = state.getBoolean("running");
    }
  }

  protected void onSaveInstanceState(Bundle b) {
    super.onSaveInstanceState(b);
    b.putInt("profile", profile);
    b.putLong("start", started);
    b.putLong("elapsed", elapsed);
    b.putBoolean("running", running);
  }

  protected void onResume() {
    super.onResume();
    cpr.visible(true);
    tick.run();
  }

  protected void onPause() {
    cpr.visible(false);
    time.removeCallbacks(tick);
    super.onPause();
  }

  Runnable tick =
      new Runnable() {
        public void run() {
          time.removeCallbacks(this);
          long n = (elapsed + (running ? SystemClock.elapsedRealtime() - started : 0)) / 100;
          time.setText(String.format(Locale.US, "%02d:%02d.%d", n / 600, n / 10 % 60, n % 10));
          start.setEnabled(!running);
          pause.setEnabled(running);
          start.setAlpha(running ? .5f : 1);
          pause.setAlpha(running ? 1 : .5f);
          start.setText(elapsed > 0 ? "Resume" : "Start");
          if (running) time.postDelayed(this, 80);
        }
      };

  void calculate() {
    double x = -1;
    try {
      x =
          Score.ratio(
              Integer.parseInt(hr.getText().toString()),
              Integer.parseInt(sbp.getText().toString()));
    } catch (NumberFormatException ignored) {
    }
    if (profile != 0) {
      double cut = Score.cutoff(profile);
      boolean high = Score.elevated(profile, x);
      String formatted = String.format(Locale.US, "%.2f", x);
      if (high && Double.parseDouble(formatted) <= cut)
        formatted = String.format(Locale.US, "%.4f", x);
      number.setText(x < 0 ? "—" : formatted);
      risk.setText(
          x < 0
              ? "Enter two positive readings"
              : cut == 0
                  ? "Ratio only • No age cutoff"
                  : high ? "Above trauma cutoff" : "At or below trauma cutoff");
      risk.setTextColor(high ? meter.colors[3] : white);
      meter.value = x;
      meter.invalidate();
      return;
    }
    int i = Score.band(x);
    String s = String.format(Locale.US, "%.2f", x);
    if (i >= 0 && Score.band(Double.parseDouble(s)) != i) s = String.format(Locale.US, "%.4f", x);
    number.setText(i < 0 ? "—" : s);
    risk.setText(
        i < 0
            ? "Enter two positive readings"
            : new String[] {
                  "Below typical range", "Typical adult range", "Watch closely", "Higher risk"
                }
                [i]);
    risk.setTextColor(i < 0 ? white : meter.colors[i]);
    meter.value = x;
    meter.invalidate();
  }

  class Meter extends View {
    double value = -1;
    int[] colors = {0xffa9c7ef, 0xff50dfbd, 0xffffcc62, 0xffff8989};

    Meter() {
      super(Main.this);
    }

    protected void onDraw(Canvas c) {
      Paint p = new Paint(1);
      float w = getWidth() - dp(32);
      c.translate(dp(16), 0);
      float[] points = {0, .5f, .7f, .9f, 1.4f};
      p.setTextSize(dp(12));
      p.setTextAlign(Paint.Align.CENTER);
      if (profile != 0) {
        float split = (float) (w * Score.cutoff(profile) / 2);
        p.setColor(colors[0]);
        c.drawRect(0, dp(11), split, dp(24), p);
        p.setColor(colors[3]);
        c.drawRect(split, dp(11), w, dp(24), p);
        p.setColor(white);
        c.drawText("0", 0, dp(44), p);
        c.drawText("" + Score.cutoff(profile), split, dp(44), p);
        c.drawText("2+", w, dp(44), p);
      } else {
        for (int i = 0; i < 4; i++) {
          float a = w * points[i] / 1.4f, b = w * points[i + 1] / 1.4f;
          p.setColor(colors[i]);
          c.drawRect(a, dp(11), b - 2, dp(24), p);
          p.setColor(white);
          c.drawText("" + points[i], a, dp(44), p);
        }
        c.drawText("1.4+", w, dp(44), p);
      }
      if (value >= 0) {
        float x = w * (float) Math.min(1, value / (profile == 0 ? 1.4 : 2));
        c.drawCircle(x, dp(17), dp(9), p);
        p.setColor(navy);
        c.drawCircle(x, dp(17), dp(5), p);
      }
    }
  }



  void settings() {
    SharedPreferences prefs = getSharedPreferences("updates", 0);
    label(updates, "GitHub updates", 22, navy);
    EditText repo =
        field(
            updates,
            "Repository URL",
            prefs.getString("repo", Updater.REPO),
            17);
    EditText branch = field(updates, "Branch", prefs.getString("branch", Updater.BRANCH), 17);
    EditText token = field(updates, "Optional token • read-only Contents access", "", 129);
    token.setHint(
        prefs.contains("key") ? "Saved • leave blank to keep" : "Public repo needs no token");
    button(
        updates,
        "Forget token",
        muted,
        v -> {
          prefs.edit().remove("key").apply();
          token.setText("");
          token.setHint("Token removed");
        });
    button(
        updates,
        "Save settings",
        navy,
        v -> {
          String r =
              repo.getText().toString().trim().replaceFirst("/$", "").replaceFirst("[.]git$", "");
          String b = branch.getText().toString().trim();
          if (!r.matches("https://github[.]com/[a-zA-Z0-9_-]+/[a-zA-Z0-9_-][a-zA-Z0-9_.-]*")
              || b.isEmpty()) {
            status.setText("Use https://github.com/owner/repository and a branch.");
            return;
          }
          try {
            SharedPreferences.Editor ed = prefs.edit().putString("repo", r).putString("branch", b);
            if (token.length() > 0) {
              ed.putString("key", Updater.crypt(token.getText().toString().trim(), true));
              token.setText("");
              token.setHint("Saved • leave blank to keep");
            }
            ed.apply(); repo.setText(r);branch.setText(b);
            status.setText("Settings saved.");
          } catch (Exception ex) {
            status.setText("Could not encrypt token. Settings unchanged.");
          }
        });
    button(
        updates,
        "Check & install update",
        teal,
        v -> {
          if (!repo.getText().toString().trim().equals(prefs.getString("repo",Updater.REPO))
              || !branch.getText().toString().trim().equals(prefs.getString("branch",Updater.BRANCH))
              || token.length()>0) {
            status.setText("Save settings first.");
            return;
          }
          if (sessionBusy()) return;
          v.setEnabled(false);
          status.setText("Checking ShockIndex.apk…");
          new Thread(
                  () -> {
                    String result;
                    try {
                      File apk = File.createTempFile("update", ".apk", getCacheDir());
                      try {
                        result = Updater.check(this, prefs, apk);
                        if (result == null && !apk.renameTo(UpdateProvider.verified(this)))
                          result = "Unable to prepare update. Check free space.";
                      } finally {
                        apk.delete();
                      }
                    } catch (Exception ex) {
                      result = "Check failed. Verify connection, saved settings, token and APK.";
                    }
                    String message = result;
                    runOnUiThread(
                        () -> {
                          v.setEnabled(true);
                          if (isDestroyed() || isFinishing()) return;
                          if (message != null) {
                            status.setText(message);
                            return;
                          }
                          if (sessionBusy()) return;
                          installUpdate();
                        });
                  })
              .start();
        });
    status = label(updates, "Installed version " + version, 16, teal);
    label(
        updates,
        "A verified update installs immediately and closes this app. Android may ask for approval. Only GitHub receives the"
            + " optional token. Readings stay on this device.",
        14,
        muted);
  }

  boolean sessionBusy() {
    if (!running && !cpr.active && cpr.total == 0 && cpr.last < 0) return false;
    status.setText("Finish timing and close the CPR session before updating.");
    return true;
  }

  void installUpdate() {
    if (sessionBusy()) return;
    try {
      if (!UpdateProvider.verified(this).isFile()) {
        status.setText("Update expired. Check again.");
        return;
      }
      if (!getPackageManager().canRequestPackageInstalls()) {
        status.setText("Allow installs from Shock Index, then return here.");
        startActivityForResult(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            android.net.Uri.parse("package:" + getPackageName())), 8);
        return;
      }
      status.setText("Installing update… Approve if Android asks.");
      if (Build.VERSION.SDK_INT >= 31) {
        try {
          InstallResult.commit(this);
          return;
        } catch (Exception unavailable) {
          // Older or restricted installers may require the interactive flow.
        }
      }
      startActivityForResult(new Intent(Intent.ACTION_INSTALL_PACKAGE)
          .setDataAndType(UpdateProvider.URI, UpdateProvider.MIME)
          .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          .putExtra(Intent.EXTRA_RETURN_RESULT, true), 9);
    } catch (RuntimeException e) {
      status.setText("Android could not open the installer. Check installation permissions.");
    }
  }

  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (request == 8) {
      if (getPackageManager().canRequestPackageInstalls()) installUpdate();
      else status.setText("Install permission was not granted.");
    } else if (request == 9) {
      status.setText(result == RESULT_OK ? "Update installed." : "Installation canceled or unsuccessful.");
    }
  }
}
