package dev.gtech.shockindex;

import android.content.*;
import android.content.pm.*;
import android.security.keystore.*;
import android.util.Base64;
import java.io.*;
import java.net.*;
import java.security.KeyStore;
import java.util.Arrays;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

class Updater {
  static String crypt(String s, boolean encrypt) throws Exception {
    KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
    ks.load(null);
    if (!ks.containsAlias("github")) {
      KeyGenerator g = KeyGenerator.getInstance("AES", "AndroidKeyStore");
      g.init(
          new KeyGenParameterSpec.Builder("github", 3)
              .setBlockModes("GCM")
              .setEncryptionPaddings("NoPadding")
              .build());
      g.generateKey();
    }
    Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
    if (encrypt) {
      c.init(1, ks.getKey("github", null));
      return Base64.encodeToString(c.getIV(), 2)
          + ":"
          + Base64.encodeToString(c.doFinal(s.getBytes("UTF-8")), 2);
    }
    String[] parts = s.split(":");
    c.init(2, ks.getKey("github", null), new GCMParameterSpec(128, Base64.decode(parts[0], 2)));
    return new String(c.doFinal(Base64.decode(parts[1], 2)), "UTF-8");
  }

  static void copy(InputStream in, OutputStream out) throws IOException {
    byte[] buf = new byte[16384];
    int total = 0, n;
    while ((n = in.read(buf)) != -1) {
      if ((total += n) > 16777216) throw new IOException();
      out.write(buf, 0, n);
    }
  }

  static final String REPO="https://github.com/G-Tech-marksman/shock-index";
  static final String BRANCH="main";
  static String check(Context ctx, SharedPreferences p, File file) throws Exception {
    return checkPath(ctx,p,file,"ShockIndex.apk");
  }
  private static String checkPath(Context ctx, SharedPreferences p, File file,String filename) throws Exception {
    String path = p.getString("repo", REPO).substring("https://github.com/".length());
    URL u =
        new URL(
            "https://api.github.com/repos/"
                + path
                + "/contents/"+filename+"?ref="
                + URLEncoder.encode(p.getString("branch", BRANCH), "UTF-8"));
    HttpURLConnection h = (HttpURLConnection) u.openConnection();
    h.setInstanceFollowRedirects(false);
    h.setConnectTimeout(10000);
    h.setReadTimeout(15000);
    h.setRequestProperty("Accept", "application/vnd.github.raw+json");
    if (p.contains("key"))
      h.setRequestProperty("Authorization", "Bearer " + crypt(p.getString("key", ""), false));
    try {
      int code = h.getResponseCode();
      if(code==404 && filename.equals("ShockIndex.apk"))
        return checkPath(ctx,p,file,"shock-index/ShockIndex.apk");
      if (code != 200) return "GitHub HTTP " + code + " • Check branch, APK path and token access.";
      try (InputStream in = h.getInputStream();
          OutputStream out = new FileOutputStream(file)) {
        copy(in, out);
      }
    } finally {
      h.disconnect();
    }
    PackageManager pm = ctx.getPackageManager();
    PackageInfo installed = pm.getPackageInfo(ctx.getPackageName(), 64);
    PackageInfo next = pm.getPackageArchiveInfo(file.getPath(), 64);
    if (next == null
        || !installed.packageName.equals(next.packageName)
        || next.signatures == null
        || !Arrays.equals(installed.signatures, next.signatures))
      return "Rejected APK • Invalid package or signature.";
    return next.versionCode > installed.versionCode ? null : "No newer version on this branch.";
  }
}
