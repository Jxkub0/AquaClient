package dev.aqua;

/** ARGB tokens for the glass look. */
final class Theme {
    static final int TEXT = 0xFFFFFFFF, DIM = 0xB3FFFFFF, FAINT = 0x66FFFFFF;
    static final int PANEL = 0x30DDE6F0, PILL = 0x1FFFFFFF, ACTIVE = 0x40FFFFFF, POPUP = 0xE6323C48;
    static final int EDGE = 0x40FFFFFF, SPECULAR = 0x90FFFFFF;
    static final int CYAN = 0xFF8FE3F0, VIOLET = 0xFFA08CFF, CHECK = 0xFF5BE37D;

    static int alpha(int color, float a) {
        return (Math.round((color >>> 24) * Math.clamp(a, 0f, 1f)) << 24) | (color & 0xFFFFFF);
    }
}
