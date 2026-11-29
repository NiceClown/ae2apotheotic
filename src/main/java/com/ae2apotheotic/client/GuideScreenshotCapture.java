package com.ae2apotheotic.client;

import com.ae2apotheotic.block.EncoderBlock;
import com.ae2apotheotic.block.ProviderBlock;
import com.ae2apotheotic.registry.ModRegistry;
import com.mojang.blaze3d.pipeline.RenderTarget;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class GuideScreenshotCapture {
    private static int captureState = -1;
    private static int waitTicks = 0;
    private static int autoTicks = 0;
    private static boolean autoDone = false;

    public static void init() {
        NeoForge.EVENT_BUS.addListener(GuideScreenshotCapture::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(GuideScreenshotCapture::onClientTick);
    }

    private static void onRegisterCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("ae2apotheotic")
                .then(Commands.literal("capture")
                    .executes(ctx -> {
                        startCapture();
                        return 1;
                    }))
        );
    }

    public static void startCapture() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        captureState = 0;
        waitTicks = 20;
        mc.options.hideGui = true;
        mc.player.getInventory().clearContent();
        if (mc.getSingleplayerServer() != null) {
            var s = mc.getSingleplayerServer();
            s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "time set 6000");
            s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "weather clear");
        }
        if (mc.gui != null && mc.gui.getChat() != null) {
            mc.gui.getChat().addClientSystemMessage(Component.literal("§d[AE2Apotheotic] Starting in-game screenshots capture..."));
        }
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        // Auto-run if launched with -Dae2apotheotic.autoCapture=true
        if (!autoDone && Boolean.getBoolean("ae2apotheotic.autoCapture")) {
            autoTicks++;
            if (autoTicks == 100) { // 5 seconds after world join
                startCapture();
            }
        }

        if (captureState < 0) return;

        if (waitTicks > 0) {
            waitTicks--;
            return;
        }

        LocalPlayer player = mc.player;

        switch (captureState) {
            case 0 -> {
                // Setup Scene 1: Pattern Encoder
                runOnServer(mc, GuideScreenshotCapture::buildEncoderScene);
                positionCamera(mc, player, 98.7, 100.3, 97.7, -33.0f, 24.0f);
                captureState = 1;
                waitTicks = 45; // wait for chunks, AE2 grid & light to render
            }
            case 1 -> {
                takeAndSave("encoder_setup.png", () -> {
                    // Setup Scene 2: Gem Pattern Provider
                    runOnServer(mc, GuideScreenshotCapture::buildGemProviderScene);
                    positionCamera(mc, player, 118.7, 100.3, 97.7, -33.0f, 24.0f);
                    captureState = 2;
                    waitTicks = 45;
                });
            }
            case 2 -> {
                takeAndSave("gem_provider_setup.png", () -> {
                    // Setup Scene 3: Infusion Pattern Provider
                    runOnServer(mc, GuideScreenshotCapture::buildInfusionProviderScene);
                    positionCamera(mc, player, 138.7, 100.3, 97.7, -33.0f, 24.0f);
                    captureState = 3;
                    waitTicks = 45;
                });
            }
            case 3 -> {
                takeAndSave("infusion_provider_setup.png", () -> {
                    captureState = -1;
                    mc.options.hideGui = false;
                    autoDone = true;
                    if (mc.gui != null && mc.gui.getChat() != null) {
                        mc.gui.getChat().addClientSystemMessage(Component.literal("§a[AE2Apotheotic] All 3 guide screenshots successfully captured and saved!"));
                    }
                    if (Boolean.getBoolean("ae2apotheotic.autoCapture")) {
                        mc.stop();
                    }
                });
            }
        }
    }

    private static void runOnServer(Minecraft mc, java.util.function.Consumer<Level> action) {
        if (mc.getSingleplayerServer() != null) {
            mc.getSingleplayerServer().execute(() -> {
                ServerPlayer sp = mc.player != null
                    ? mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID())
                    : null;
                ServerLevel level = sp != null ? sp.level() : mc.getSingleplayerServer().overworld();
                action.accept(level);
            });
        } else if (mc.level != null) {
            action.accept(mc.level);
        }
    }

    private static void positionCamera(Minecraft mc, LocalPlayer player, double x, double y, double z, float yaw, float pitch) {
        if (mc.getSingleplayerServer() != null) {
            mc.getSingleplayerServer().execute(() -> {
                ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(player.getUUID());
                if (sp != null) {
                    sp.getAbilities().mayfly = true;
                    sp.getAbilities().flying = true;
                    sp.onUpdateAbilities();
                    sp.setPos(x, y, z);
                    sp.connection.teleport(x, y, z, yaw, pitch);
                }
            });
        }
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.setPos(x, y, z);
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yRotO = yaw;
        player.xRotO = pitch;
    }

    private static void buildEncoderScene(Level level) {
        // Clear all three scene volumes so neighboring platforms never appear in the sky backdrop
        clearArea(level, 96, 99, 96, 145, 104, 105);
        // Floor
        for (int x = 97; x <= 103; x++) {
            for (int z = 97; z <= 103; z++) {
                level.setBlock(new BlockPos(x, 99, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
            }
        }
        // Wall behind
        for (int x = 97; x <= 103; x++) {
            for (int y = 100; y <= 102; y++) {
                level.setBlock(new BlockPos(x, y, 103), Blocks.STONE_BRICKS.defaultBlockState(), 3);
            }
        }
        // Center block facing camera (NORTH), leaving west side visible in 3/4 view
        level.setBlock(new BlockPos(100, 100, 100),
            ModRegistry.PATTERN_ENCODER.get().defaultBlockState().setValue(EncoderBlock.FACING, Direction.NORTH), 3);
        // AE2 Energy Cell & Drive behind/beside
        level.setBlock(new BlockPos(101, 100, 100), getBlockOr("ae2:creative_energy_cell", Blocks.CHISELED_QUARTZ_BLOCK), 3);
        level.setBlock(new BlockPos(100, 100, 101), getBlockOr("ae2:drive", Blocks.CHISELED_STONE_BRICKS), 3);
        // Invisible lighting (avoid floating glowstone entering top of frame)
        level.setBlock(new BlockPos(100, 103, 100), Blocks.LIGHT.defaultBlockState(), 3);
    }

    private static void buildGemProviderScene(Level level) {
        clearArea(level, 96, 99, 96, 145, 104, 105);
        // Floor
        for (int x = 117; x <= 123; x++) {
            for (int z = 97; z <= 103; z++) {
                level.setBlock(new BlockPos(x, 99, z), Blocks.POLISHED_ANDESITE.defaultBlockState(), 3);
            }
        }
        // Wall behind
        for (int x = 117; x <= 123; x++) {
            for (int y = 100; y <= 102; y++) {
                level.setBlock(new BlockPos(x, y, 103), Blocks.STONE_BRICKS.defaultBlockState(), 3);
            }
        }
        // Provider facing camera (NORTH), powered online by ME creative energy cell behind so west conduit stays visible
        level.setBlock(new BlockPos(120, 100, 100),
            ModRegistry.GEM_PROVIDER.get().defaultBlockState().setValue(ProviderBlock.FACING, Direction.NORTH), 3);
        // Gem Case directly adjacent
        level.setBlock(new BlockPos(121, 100, 100), getBlockOr("apotheosis:gem_case", Blocks.CHEST), 3);
        // Powered AE2 ME network directly adjacent behind
        level.setBlock(new BlockPos(120, 100, 101), getBlockOr("ae2:creative_energy_cell", Blocks.CHISELED_QUARTZ_BLOCK), 3);
        level.setBlock(new BlockPos(119, 100, 101), getBlockOr("ae2:drive", Blocks.CHISELED_STONE_BRICKS), 3);
        // Invisible lighting
        level.setBlock(new BlockPos(120, 103, 100), Blocks.LIGHT.defaultBlockState(), 3);
    }

    private static void buildInfusionProviderScene(Level level) {
        clearArea(level, 96, 99, 96, 145, 104, 105);
        // Floor
        for (int x = 137; x <= 143; x++) {
            for (int z = 97; z <= 103; z++) {
                level.setBlock(new BlockPos(x, 99, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 3);
            }
        }
        // Bookshelves behind
        for (int x = 137; x <= 143; x++) {
            for (int y = 100; y <= 102; y++) {
                level.setBlock(new BlockPos(x, y, 103), getBlockOr("apothic_enchanting:infused_hellshelf", Blocks.BOOKSHELF), 3);
            }
        }
        // Provider facing camera (NORTH), powered online by ME creative energy cell behind so west XP glass window stays visible
        level.setBlock(new BlockPos(140, 100, 100),
            ModRegistry.INFUSION_PROVIDER.get().defaultBlockState().setValue(ProviderBlock.FACING, Direction.NORTH), 3);
        // Raven's Enchanting Table directly adjacent
        level.setBlock(new BlockPos(141, 100, 100), getBlockOr("apothic_enchanting:raven_enchanting_table", Blocks.ENCHANTING_TABLE), 3);
        // Powered AE2 ME network + tank directly adjacent behind
        level.setBlock(new BlockPos(140, 100, 101), getBlockOr("ae2:creative_energy_cell", Blocks.CHISELED_QUARTZ_BLOCK), 3);
        level.setBlock(new BlockPos(139, 100, 101), getBlockOr("ae2:drive", Blocks.CHISELED_STONE_BRICKS), 3);
        level.setBlock(new BlockPos(141, 100, 101), getBlockOr("ae2:sky_stone_tank", Blocks.LIME_STAINED_GLASS), 3);
        // Invisible lighting
        level.setBlock(new BlockPos(140, 103, 100), Blocks.LIGHT.defaultBlockState(), 3);
    }

    private static void clearArea(Level level, int x1, int y1, int z1, int x2, int y2, int z2) {
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static BlockState getBlockOr(String id, net.minecraft.world.level.block.Block fallback) {
        var opt = BuiltInRegistries.BLOCK.getOptional(Identifier.parse(id));
        return opt.map(net.minecraft.world.level.block.Block::defaultBlockState).orElseGet(fallback::defaultBlockState);
    }

    private static void takeAndSave(String filename, Runnable onDone) {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget rt = mc.getMainRenderTarget();
        Screenshot.takeScreenshot(rt, nativeImage -> {
            try {
                Path temp = Files.createTempFile("ae2apoth_ss_", ".png");
                nativeImage.writeToFile(temp);
                nativeImage.close();

                // Load and optimize to 560px width
                BufferedImage raw = ImageIO.read(temp.toFile());
                Files.deleteIfExists(temp);

                int targetW = 560;
                int targetH = (int) Math.round(raw.getHeight() * ((double) targetW / raw.getWidth()));

                BufferedImage scaled = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = scaled.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.drawImage(raw, 0, 0, targetW, targetH, null);
                g.dispose();

                // Save to guide paths
                saveToGuide(scaled, filename);
            } catch (Exception e) {
                e.printStackTrace();
            }
            onDone.run();
        });
    }

    private static void saveToGuide(BufferedImage img, String filename) throws IOException {
        String base = System.getProperty("ae2apotheotic.outputDir", "src/main/resources/assets/ae2/ae2guide/");
        File f1 = new File(base, "ae2apotheotic/assets/" + filename);
        File f2 = new File(base, "_ru_ru/ae2apotheotic/assets/" + filename);
        f1.getParentFile().mkdirs();
        f2.getParentFile().mkdirs();
        ImageIO.write(img, "png", f1);
        ImageIO.write(img, "png", f2);
        System.out.println("[AE2Apotheotic] Saved in-game screenshot: " + f1.getAbsolutePath() + " (" + (f1.length() / 1024) + " KB)");
    }
}
