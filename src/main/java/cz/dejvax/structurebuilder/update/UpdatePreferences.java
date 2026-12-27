package cz.dejvax.structurebuilder.update;

import com.google.gson.*;
import java.io.IOException;
import java.nio.file.*;

/** Client preference, separate from every world and road project. */
public final class UpdatePreferences {
    private final Path file;
    private boolean enabled = true;
    private UpdateCatalog.Policy policy=UpdateCatalog.Policy.RECOMMENDED;
    public UpdatePreferences(Path file) {
        this.file = file;
        try {
            if (Files.exists(file) && Files.size(file) <= 16384) {
                var json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if (json.has("updateNotifications")) enabled = json.get("updateNotifications").getAsBoolean();
                if(json.has("channels"))policy=UpdateCatalog.Policy.valueOf(json.get("channels").getAsString());
            }
        } catch (IOException | RuntimeException ignored) { /* Bad preferences must not prevent starting the game. */ }
    }
    public boolean enabled() { return enabled; }
    public UpdateCatalog.Policy policy(){return policy;}
    public void cyclePolicy() throws IOException {policy=UpdateCatalog.Policy.values()[(policy.ordinal()+1)%3];setEnabled(enabled);}
    public void setEnabled(boolean value) throws IOException {
        enabled = value;
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, "{\n  \"updateNotifications\": " + value + ",\n  \"channels\": \""+policy.name()+"\"\n}\n");
        try { Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
        catch (AtomicMoveNotSupportedException e) { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING); }
    }
}
