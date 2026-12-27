package aurick.opsec.mod.util;

import aurick.opsec.mod.Opsec;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryUtil;

import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * JSON file pickers. Minecraft 26.3 replaced GLFW and tinyfd with SDL, whose dialogs open from the
 * main thread and answer later, possibly on another thread.
 */
public final class FileDialogs {
    private FileDialogs() {}

    public static void openJson(Consumer<Path> picked) { show(null, picked); }

    public static void saveJson(String name, Consumer<Path> picked) { show(name, picked); }

    private static void show(String saveAs, Consumer<Path> picked) {
        // SDL reads the filter until it calls back, so both are freed there.
        SDL_DialogFileFilter.Buffer filter = SDL_DialogFileFilter.calloc(1);
        var label = MemoryUtil.memUTF8("JSON Files (*.json)");
        var pattern = MemoryUtil.memUTF8("json");
        filter.get(0).name(label).pattern(pattern);
        SDL_DialogFileCallback[] self = new SDL_DialogFileCallback[1];
        self[0] = SDL_DialogFileCallback.create((userdata, files, index) -> {
            Path path = null;
            if (files == MemoryUtil.NULL) {
                Opsec.LOGGER.error("[OpSec] The file dialog could not be opened");
            } else {
                long first = MemoryUtil.memGetAddress(files);
                if (first != MemoryUtil.NULL) path = Path.of(MemoryUtil.memUTF8(first));
            }
            Path result = path;
            Minecraft.getInstance().execute(() -> {
                self[0].free();
                filter.free();
                MemoryUtil.memFree(label);
                MemoryUtil.memFree(pattern);
                if (result != null) picked.accept(result);
            });
        });
        long window = Minecraft.getInstance().getWindow().handle();
        if (saveAs == null) SDLDialog.SDL_ShowOpenFileDialog(self[0], 0, window, filter, (CharSequence) null, false);
        else SDLDialog.SDL_ShowSaveFileDialog(self[0], 0, window, filter, saveAs);
    }
}
