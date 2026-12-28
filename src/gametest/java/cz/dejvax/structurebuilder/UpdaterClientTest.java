package cz.dejvax.structurebuilder;

import com.sun.net.httpserver.HttpServer;
import cz.dejvax.structurebuilder.client.*;
import cz.dejvax.structurebuilder.test.ChatMessagesAccessor;
import cz.dejvax.structurebuilder.update.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.*;

public final class UpdaterClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c){try{scenario(c);}catch(Exception e){throw new RuntimeException(e);}}
    private void scenario(ClientGameTestContext c)throws Exception{
        AtomicInteger requests=new AtomicInteger(),status=new AtomicInteger(200);
        AtomicReference<String> body=new AtomicReference<>(catalog("0.3.2-beta","26.3","BETA"));
        var fixture=HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(),0),0);
        fixture.createContext("/updates",exchange->{requests.incrementAndGet();byte[] bytes=body.get().getBytes(StandardCharsets.UTF_8);exchange.sendResponseHeaders(status.get(),bytes.length);exchange.getResponseBody().write(bytes);exchange.close();});fixture.start();
        Path config=Files.createTempDirectory("structure-updater-test").resolve("client.json");URI endpoint=URI.create("http://localhost:"+fixture.getAddress().getPort()+"/updates");
        AtomicReference<ClientUpdateChecker> ref=new AtomicReference<>();
        try(var world=c.worldBuilder().create()){
            world.getConnection().waitForChunksRender();
            c.runOnClient(mc->{
                if(!ClientUpdateChecker.INSTANCE.installed().equals(FabricLoader.getInstance().getModContainer(StructureBuilder.MOD_ID).orElseThrow().getMetadata().getVersion().getFriendlyString()))throw new AssertionError("Not reading installed mod metadata");
                var checker=new ClientUpdateChecker(config,ClientUpdateChecker.INSTANCE.installed(),"26.3","0.20.1",()->{
                    if(net.minecraft.client.Minecraft.getInstance().isSameThread())throw new AssertionError("HTTP on game thread");
                    return UpdateHttpClient.fetch(endpoint,Duration.ofSeconds(3));
                },0);
                ref.set(checker);checker.joinedWorld();
            });
            c.waitFor(mc->ref.get().session().status()==UpdateCheckSession.Status.AVAILABLE,300);
            c.runOnClient(mc->{
                var checker=ref.get();checker.tick(mc);checker.tick(mc);checker.joinedWorld();
                var messages=((ChatMessagesAccessor)mc.gui.hud.getChat()).structurebuilder$messages().stream().filter(m->m.content().getString().startsWith("[Dejvax Structure Builder]")).toList();
                if(messages.size()!=1)throw new AssertionError("Expected one update notification, got "+messages.size());
                List<ClickEvent> links=new ArrayList<>();messages.getFirst().content().visit((style,text)->{if(style.getClickEvent()!=null)links.add(style.getClickEvent());return Optional.empty();},Style.EMPTY);
                if(links.size()!=2||links.stream().anyMatch(e->!(e instanceof ClickEvent.OpenUrl)))throw new AssertionError("Notification links are not OPEN_URL");
                if(requests.get()!=1)throw new AssertionError("Automatic HTTP repeated");
                mc.gui.setScreen(new UpdateScreen(null,checker));mc.options.chatLinks().set(true);mc.options.chatLinksPrompt().set(true);
            });
            c.waitTicks(4);c.takeScreenshot("030-updater-available");c.clickScreenButton("structurebuilder.update.download");
            c.waitFor(mc->mc.gui.screen()!=null&&mc.gui.screen().getClass().getSimpleName().equals("ConfirmLinkScreen"),100);c.takeScreenshot("030-open-url-download");c.clickScreenButton("gui.no");c.waitForScreen(UpdateScreen.class);
            c.clickScreenButton("structurebuilder.update.changelog");c.waitFor(mc->mc.gui.screen()!=null&&mc.gui.screen().getClass().getSimpleName().equals("ConfirmLinkScreen"),100);c.clickScreenButton("gui.no");c.waitForScreen(UpdateScreen.class);
            c.clickScreenButton("structurebuilder.update.notifications.on");
            c.runOnClient(mc->{if(new UpdatePreferences(config).enabled())throw new AssertionError("Disabled preference not saved");});
            body.set(catalog("99.0.0-alpha","26.3","ALPHA"));c.clickScreenButton("structurebuilder.update.check");c.waitFor(mc->ref.get().session().status()==UpdateCheckSession.Status.CURRENT,200);
            body.set(catalog("99.0.0-beta","26.4","BETA"));c.clickScreenButton("structurebuilder.update.check");c.waitFor(mc->ref.get().session().status()==UpdateCheckSession.Status.CURRENT,200);
            status.set(503);c.clickScreenButton("structurebuilder.update.check");c.waitFor(mc->ref.get().session().status()==UpdateCheckSession.Status.FAILED,200);c.takeScreenshot("030-updater-unavailable");
            status.set(200);body.set(catalog("0.3.2-beta","26.3","BETA"));c.clickScreenButton("structurebuilder.update.check");c.waitFor(mc->ref.get().session().status()==UpdateCheckSession.Status.AVAILABLE,200);
            c.runOnClient(mc->{ref.get().tick(mc);long notices=((ChatMessagesAccessor)mc.gui.hud.getChat()).structurebuilder$messages().stream().filter(m->m.content().getString().startsWith("[Dejvax Structure Builder]")).count();if(notices!=1)throw new AssertionError("Manual check repeated notification");mc.gui.setScreen(null);});
        }finally{fixture.stop(0);Files.deleteIfExists(config);Files.deleteIfExists(config.getParent());}
    }
    private static String catalog(String version,String minecraft,String channel){
        var r=new com.google.gson.JsonObject();r.addProperty("version",version);r.addProperty("loader","fabric");r.addProperty("environment","*");r.addProperty("channel",channel);
        r.add("minecraftVersions",com.google.gson.JsonParser.parseString("[\""+minecraft+"\"]"));r.add("loaderVersions",com.google.gson.JsonParser.parseString("[\">=0.20.1\"]"));
        r.addProperty("downloadUrl","https://github.com/dejviiikk/dejvax-structure-builder/releases/download/v"+version+"/mod.jar");r.addProperty("changelogUrl","https://github.com/dejviiikk/dejvax-structure-builder/releases/tag/v"+version);
        var mod=new com.google.gson.JsonObject();mod.addProperty("modId",StructureBuilder.MOD_ID);mod.addProperty("repository","dejviiikk/dejvax-structure-builder");var releases=new com.google.gson.JsonArray();releases.add(r);mod.add("releases",releases);
        var root=new com.google.gson.JsonObject();root.addProperty("schemaVersion",1);var mods=new com.google.gson.JsonArray();mods.add(mod);root.add("mods",mods);return root.toString();
    }
}
