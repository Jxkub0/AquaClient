/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;

/** Finds the pictures on the page of an addon and reads them: only from where GitHub keeps them, and never at full size. */
final class WebPictures {
    private static final Set<String> HOSTS = Set.of("raw.githubusercontent.com", "github.com", "user-images.githubusercontent.com", "private-user-images.githubusercontent.com",
        "github-production-user-asset-6210df.s3.amazonaws.com", "objects.githubusercontent.com", "i.imgur.com", "cdn.modrinth.com");
    private static final Pattern LINK = Pattern.compile("!\\[[^]]*]\\(\\s*<?([^)\\s>]+)|<img[^>]+?src\\s*=\\s*[\"']([^\"']+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern SMALL = Pattern.compile("(?i)badge|shield|logo|icon|favicon|avatar|button|\\.svg|\\.webp");
    private static final long MOST_BYTES = 12L << 20, MOST_PIXELS = 48_000_000;
    private static final int MOST = 12;

    private WebPictures() {}

    /** The pictures in a page of the repository key, "owner/name", as links that may be opened. */
    static List<String> of(String page, String key) {
        Set<String> found = new LinkedHashSet<>();
        Matcher m = LINK.matcher(page);
        while (m.find() && found.size() < MOST) {
            String link = resolve(m.group(1) != null ? m.group(1) : m.group(2), key);
            if (link != null) found.add(link);
        }
        return new ArrayList<>(found);
    }

    private static String resolve(String link, String key) {
        link = link.strip().replace(" ", "%20").replace("&amp;", "&");
        try {
            if (link.startsWith("//")) link = "https:" + link;
            if (!link.matches("(?i)[a-z][a-z0-9+.-]*:.*")) {
                while (link.startsWith("./") || link.startsWith("/")) link = link.substring(link.indexOf('/') + 1);
                link = "https://raw.githubusercontent.com/" + key + "/HEAD/" + link;
            }
            URI uri = URI.create(link).normalize();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || !HOSTS.contains(uri.getHost().toLowerCase(Locale.ROOT))) return null;
            String path = String.valueOf(uri.getRawPath());
            if (SMALL.matcher(path.substring(path.lastIndexOf('/') + 1)).find()) return null;
            // A link to the page about a file, not to the file.
            Matcher file = Pattern.compile("/([^/]+/[^/]+)/(?:blob|raw)/(.+)").matcher(path);
            return uri.getHost().equalsIgnoreCase("github.com") && file.matches() ? "https://raw.githubusercontent.com/" + file.group(1) + "/" + file.group(2) : uri.toString();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** least: smaller ones are no screenshots. */
    static NativeImage load(String url, int mostW, int mostH, int least, Pictures.Picture p) throws IOException, InterruptedException {
        return decode(AddonStore.fetch(url, MOST_BYTES, HOSTS), mostW, mostH, least, p);
    }

    /** What it says about its size is read before any of it is unpacked. */
    private static NativeImage decode(byte[] file, int mostW, int mostH, int least, Pictures.Picture p) throws IOException {
        BufferedImage read;
        try (MemoryCacheImageInputStream in = new MemoryCacheImageInputStream(new ByteArrayInputStream(file))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw new IOException("not a picture that can be shown");
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                p.width = reader.getWidth(0);
                p.height = reader.getHeight(0);
                if (Math.min(p.width, p.height) < least) throw new IOException("too small");
                if ((long) p.width * p.height > MOST_PIXELS) throw new IOException("too large");
                ImageReadParam how = reader.getDefaultReadParam();
                // Twice as many pixels as needed are enough to make a smooth picture of.
                int skip = Math.max(1, (int) (Math.max((float) p.width / mostW, (float) p.height / mostH) / 2));
                how.setSourceSubsampling(skip, skip, 0, 0);
                read = reader.read(0, how);
            } finally {
                reader.dispose();
            }
        }
        int fw = read.getWidth(), fh = read.getHeight();
        float k = Math.min(1, Math.min((float) mostW / fw, (float) mostH / fh));
        int w = Math.max(1, Math.round(fw * k)), h = Math.max(1, Math.round(fh * k));
        int[] from = read.getRGB(0, 0, fw, fh, null, 0, fw);
        NativeImage to = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) {
            int y0 = (int) ((long) y * fh / h), y1 = Math.max(y0 + 1, (int) ((long) (y + 1) * fh / h));
            for (int x = 0; x < w; x++) {
                int x0 = (int) ((long) x * fw / w), x1 = Math.max(x0 + 1, (int) ((long) (x + 1) * fw / w));
                long a = 0, r = 0, g = 0, b = 0;
                int n = 0;
                for (int py = y0; py < y1; py++)
                    for (int px = x0; px < x1; px++, n++) {
                        int c = from[py * fw + px], o = c >>> 24;
                        a += o;
                        r += (long) (c >> 16 & 0xFF) * o;
                        g += (long) (c >> 8 & 0xFF) * o;
                        b += (long) (c & 0xFF) * o;
                    }
                to.setPixel(x, y, a == 0 ? 0 : (int) (a / n) << 24 | (int) (r / a) << 16 | (int) (g / a) << 8 | (int) (b / a));
            }
        }
        return to;
    }
}
