package ch.plum.re2recomp;

import android.content.Context;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Online catalog for compatible Turnip packages published by StevenMXZ. */
final class StevenMXZDriverCatalog {
    private static final String RELEASES_URL =
            "https://api.github.com/repos/StevenMXZ/Adreno-Tools-Drivers/releases?per_page=100";

    static final class Asset {
        final String title, tag, name, url, vulkanVersion;
        final long size;

        Asset(String title, String tag, String name, String url, String vulkanVersion, long size) {
            this.title = title;
            this.tag = tag;
            this.name = name;
            this.url = url;
            this.vulkanVersion = vulkanVersion;
            this.size = size;
        }

        String label() {
            String vk = vulkanVersion.isEmpty() ? "" : " · Vulkan " + vulkanVersion;
            return title + " · " + tag + "\n" + name + vk
                    + String.format(Locale.US, " · %.1f MB", size / (1024.0 * 1024.0));
        }
    }

    static List<Asset> fetchCompatible(Context context) throws Exception {
        int tier = detectAdrenoTier();
        if (tier == 0) {
            throw new IllegalStateException("No se pudo identificar el nivel Adreno de este dispositivo.");
        }

        HttpURLConnection c = (HttpURLConnection) new URL(RELEASES_URL).openConnection();
        c.setRequestMethod("GET");
        c.setConnectTimeout(15000);
        c.setReadTimeout(25000);
        c.setRequestProperty("Accept", "application/vnd.github+json");
        c.setRequestProperty("User-Agent", "Project-Raccoon-Android");
        c.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
        try {
            int code = c.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new IllegalStateException("GitHub API respondió HTTP " + code);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    if (out.size() > 5 * 1024 * 1024) {
                        throw new IllegalStateException("La lista de versiones es demasiado grande.");
                    }
                }
            }

            JSONArray releases = new JSONArray(new String(out.toByteArray(), StandardCharsets.UTF_8));
            List<Asset> result = new ArrayList<>();
            boolean samsung = Build.MANUFACTURER != null
                    && Build.MANUFACTURER.toLowerCase(Locale.ROOT).contains("samsung");

            for (int i = 0; i < releases.length(); i++) {
                JSONObject release = releases.optJSONObject(i);
                if (release == null || release.optBoolean("draft", false)) continue;
                String title = release.optString("name", release.optString("tag_name", "Turnip"));
                String tag = release.optString("tag_name", "");
                String body = release.optString("body", "");
                String details = (title + " " + tag + " " + body).toLowerCase(Locale.ROOT);
                if (!details.contains("turnip") || !compatibleWithTier(details, tier)) continue;
                if (requiresNewerAndroid(details) && Build.VERSION.SDK_INT < 33) continue;

                String vk = "";
                java.util.regex.Matcher vm = java.util.regex.Pattern
                        .compile("vulkan\\s+version\\s*[: ]\\s*([0-9.]+)", java.util.regex.Pattern.CASE_INSENSITIVE)
                        .matcher(body);
                if (vm.find()) vk = vm.group(1);

                JSONArray assets = release.optJSONArray("assets");
                if (assets == null) continue;
                for (int j = 0; j < assets.length(); j++) {
                    JSONObject asset = assets.optJSONObject(j);
                    if (asset == null) continue;
                    String name = asset.optString("name", "");
                    String lowerName = name.toLowerCase(Locale.ROOT);
                    if (!lowerName.endsWith(".zip")) continue;
                    if (!samsung && lowerName.contains("oneui")) continue;
                    if (!compatibleAsset(details, lowerName, tier)) continue;
                    String url = asset.optString("browser_download_url", "");
                    if (url.isEmpty()) continue;
                    long size = asset.optLong("size", 0L);
                    result.add(new Asset(title, tag, name, url, vk, size));
                }
            }
            return result;
        } finally {
            c.disconnect();
        }
    }

    static File download(Context context, Asset asset) throws Exception {
        File dir = new File(context.getCacheDir(), "driver_downloads");
        if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("No se pudo crear la carpeta temporal.");
        String safe = asset.name.replaceAll("[^A-Za-z0-9._-]", "_");
        File target = new File(dir, safe + ".part");
        File done = new File(dir, safe);
        HttpURLConnection c = (HttpURLConnection) new URL(asset.url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(45000);
        c.setRequestProperty("User-Agent", "Project-Raccoon-Android");
        try {
            int code = c.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) throw new IllegalStateException("Descarga HTTP " + code);
            long declared = c.getContentLengthLong();
            if (declared > 100L * 1024L * 1024L) throw new IllegalStateException("El paquete excede el tamaño permitido.");
            try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(target)) {
                byte[] buf = new byte[65536];
                int n;
                long total = 0;
                while ((n = in.read(buf)) > 0) {
                    total += n;
                    if (total > 100L * 1024L * 1024L) throw new IllegalStateException("El paquete excede el tamaño permitido.");
                    out.write(buf, 0, n);
                }
                out.flush();
            }
            if (done.exists() && !done.delete()) throw new IllegalStateException("No se pudo reemplazar la descarga temporal.");
            if (!target.renameTo(done)) throw new IllegalStateException("No se pudo finalizar la descarga.");
            return done;
        } catch (Exception e) {
            target.delete();
            throw e;
        } finally {
            c.disconnect();
        }
    }

    private static boolean compatibleWithTier(String text, int tier) {
        boolean a6 = text.contains("a6xx") || text.contains("adreno 6");
        boolean a7 = text.contains("a7xx") || text.contains("adreno 7");
        boolean a8 = text.contains("a8xx") || text.contains("gen8") || text.contains("adreno 8");
        boolean universal = a6 && a7 && a8;
        if (tier == 8) return a8 || universal;
        if (tier == 7) return a7 || universal;
        if (tier == 6) return a6 || universal;
        return false;
    }

    private static boolean compatibleAsset(String releaseText, String assetName, int tier) {
        boolean gen8Asset = assetName.contains("gen8") || assetName.contains("a8xx");
        if (gen8Asset) return tier == 8;

        // These filenames are the separate A6xx/A7xx packages shipped beside Gen8 assets.
        if (assetName.contains("v27.0.0-r2") || assetName.contains("v27.0.0-r1")) {
            return tier == 7;
        }
        if (assetName.contains("v26.3.0")) {
            return tier == 6 || tier == 7;
        }

        boolean mentionsAllTiers = releaseText.contains("a6xx")
                && releaseText.contains("a7xx") && releaseText.contains("a8xx");
        boolean releaseUniversal = mentionsAllTiers
                && (releaseText.contains("single driver")
                    || releaseText.contains("compatible with a6xx"));
        if (releaseUniversal) return true;

        if (tier == 8) {
            return (releaseText.contains("a8xx") || releaseText.contains("adreno 8"))
                    && !releaseText.contains("a7xx") && !releaseText.contains("a6xx");
        }
        if (tier == 7) return releaseText.contains("a7xx");
        if (tier == 6) return releaseText.contains("a6xx");
        return false;
    }

    private static boolean requiresNewerAndroid(String text) {
        return text.contains("android 13+") || text.contains("android 13 or newer");
    }

    private static int detectAdrenoTier() {
        String gpu = readText(new File("/sys/class/kgsl/kgsl-3d0/gpu_model")).toLowerCase(Locale.ROOT);
        String soc = "";
        if (Build.VERSION.SDK_INT >= 31 && Build.SOC_MODEL != null) soc = Build.SOC_MODEL.toLowerCase(Locale.ROOT);
        String all = gpu + " " + soc + " " + String.valueOf(Build.HARDWARE).toLowerCase(Locale.ROOT);
        if (all.contains("830") || all.contains("840") || all.contains("825")
                || all.contains("829") || all.contains("810") || all.contains("sm8750")
                || all.contains("8 elite")) return 8;
        if (all.contains("750") || all.contains("740") || all.contains("730")
                || all.contains("725") || all.contains("720") || all.contains("710")
                || all.contains("sm8650") || all.contains("sm8550")) return 7;
        if (all.contains("660") || all.contains("650") || all.contains("640")
                || all.contains("630") || all.contains("620") || all.contains("sm8450")
                || all.contains("sm8550-a")) return 6;
        return 0;
    }

    private static String readText(File file) {
        if (!file.isFile()) return "";
        try (InputStream in = new java.io.FileInputStream(file)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[128];
            int n;
            while ((n = in.read(b)) > 0) out.write(b, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8).trim();
        } catch (Exception ignored) {
            return "";
        }
    }

    private StevenMXZDriverCatalog() { }
}
