import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Reproducible pixel-art asset generator for AE2 Apotheotic Automation ("Native AE2 Steel x Apotheotic Arcane").
 * Generates:
 *  - Crisp 16x16 block textures (+ 4-frame animated emissive states and .png.mcmeta files)
 *  - Crisp 16x16 encoded pattern item sprites based on AE2's blank_pattern.png casing
 *  - Isometric mod logo (src/main/resources/logo.png) and CurseForge avatar (art/curseforge_icon.png)
 *
 * Run:
 *   java art/GenArt.java <AE2 jar or blank_pattern.png> [repo root] [preview dir]
 */
public class GenArt {
    // ------------------------------------------------------------------------------------------------------------
    // Shared palette ("Native AE2 Steel x Apotheotic Arcane")

    // AE2 Steel Frame
    private static final int STEEL_HI     = 0xFFA6AEBD;
    private static final int STEEL_ML     = 0xFF8E96A6;
    private static final int STEEL_MID    = 0xFF7A8291;
    private static final int STEEL_SH     = 0xFF535A68;
    private static final int STEEL_BEVEL  = 0xFF2F343E;
    private static final int STEEL_RECESS = 0xFF1E2129;

    // Apotheotic Obsidian / Slate Inlay
    private static final int OBS_RIM      = 0xFF3C384B;
    private static final int OBS_MID      = 0xFF262430;
    private static final int OBS_DEEP     = 0xFF1B1924;

    // Pattern Encoder accent (Arcane Fluix)
    private static final int FLUIX_CORE   = 0xFFDDD0FF;
    private static final int FLUIX_GLOW   = 0xFFB89EFF;
    private static final int FLUIX_MID    = 0xFF8F6CE8;
    private static final int FLUIX_DARK   = 0xFF593DA3;
    private static final int FLUIX_DIM    = 0xFF372763;

    // Gem Pattern Provider accent (Certus Teal + Antique Gold)
    private static final int TEAL_CORE    = 0xFFC8F4FF;
    private static final int TEAL_GLOW    = 0xFF7CD8F0;
    private static final int TEAL_MID     = 0xFF4AA8C8;
    private static final int TEAL_DARK    = 0xFF255B70;
    private static final int TEAL_OFF     = 0xFF1E3A47;
    private static final int GOLD_HI      = 0xFFECC768;
    private static final int GOLD_MID     = 0xFFD4A43A;
    private static final int GOLD_DARK    = 0xFF8C671E;
    private static final int GOLD_DEEP    = 0xFF5A4014;

    // Infusion Pattern Provider accent (Amethyst + Liquid XP)
    private static final int AME_CORE     = 0xFFF6C4EA;
    private static final int AME_GLOW     = 0xFFDF82C8;
    private static final int AME_MID      = 0xFFB84D9E;
    private static final int AME_DARK     = 0xFF5C2350;
    private static final int AME_OFF      = 0xFF381A33;
    private static final int XP_HI        = 0xFFA6F07E;
    private static final int XP_MID       = 0xFF70D44B;
    private static final int XP_DARK      = 0xFF3B8A2A;
    private static final int XP_OFF       = 0xFF1F4219;
    private static final int XP_GLASS     = 0xFF2C5428;

    private static final String SHIMMER_MCMETA = """
        {
          "animation": {
            "interpolate": true,
            "frametime": 8
          }
        }
        """;

    private static final String SLOW_SHIMMER_MCMETA = """
        {
          "animation": {
            "interpolate": true,
            "frametime": 10
          }
        }
        """;

    public static void main(String[] args) throws Exception {
        String ae2Source = args.length > 0 ? args[0] : "D:/ai2/appliedenergistics2-26.1.13-beta.jar";
        String root = args.length > 1 ? args[1] : ".";
        String previewDir = args.length > 2 ? args[2] : null;

        String blockDir = root + "/src/main/resources/assets/ae2apotheotic/textures/block";
        String itemDir = root + "/src/main/resources/assets/ae2apotheotic/textures/item";
        String logoOut = root + "/src/main/resources/logo.png";
        String iconOut = root + "/art/curseforge_icon.png";

        BufferedImage blankPattern = loadBlankPattern(ae2Source);

        generateBlockTextures(blockDir);
        generatePatternItems(blankPattern, itemDir);
        logoScene(logoOut, blockDir, itemDir);
        icon(iconOut, blockDir);

        if (previewDir != null) {
            preview(previewDir, blockDir, itemDir);
        }
    }

    private static BufferedImage loadBlankPattern(String path) throws Exception {
        File f = new File(path);
        if (path.endsWith(".jar") || path.endsWith(".zip")) {
            try (ZipFile zip = new ZipFile(f)) {
                ZipEntry entry = zip.getEntry("assets/ae2/textures/item/blank_pattern.png");
                if (entry == null) {
                    throw new IllegalArgumentException("blank_pattern.png not found in " + path);
                }
                try (InputStream in = zip.getInputStream(entry)) {
                    return ImageIO.read(in);
                }
            }
        }
        return ImageIO.read(f);
    }

    // ------------------------------------------------------------------------------------------------------------
    // 16x16 Block Textures

    private static void generateBlockTextures(String blockDir) throws Exception {
        new File(blockDir).mkdirs();

        // Remove legacy unused/replaced 32x32 block textures if present
        for (String legacy : new String[] {
            "pattern_encoder.png",
            "gem_pattern_provider.png",
            "gem_pattern_provider_front.png",
            "gem_pattern_provider_top.png",
            "gem_pattern_provider_side.png",
            "infusion_pattern_provider.png",
            "infusion_pattern_provider_front.png",
            "infusion_pattern_provider_top.png",
            "infusion_pattern_provider_side.png"
        }) {
            Files.deleteIfExists(Path.of(blockDir, legacy));
        }

        // ---- 1. Pattern Encoder (Arcane Fluix + AE2 Steel) ----
        writeAnimated(blockDir + "/pattern_encoder_front.png", SLOW_SHIMMER_MCMETA, new BufferedImage[] {
            renderGrid(ENCODER_FRONT, encoderPalette(0)),
            renderGrid(ENCODER_FRONT, encoderPalette(1)),
            renderGrid(ENCODER_FRONT, encoderPalette(2)),
            renderGrid(ENCODER_FRONT, encoderPalette(1))
        });
        writeAnimated(blockDir + "/pattern_encoder_top.png", SLOW_SHIMMER_MCMETA, new BufferedImage[] {
            renderGrid(ENCODER_TOP, encoderPalette(0)),
            renderGrid(ENCODER_TOP, encoderPalette(1)),
            renderGrid(ENCODER_TOP, encoderPalette(2)),
            renderGrid(ENCODER_TOP, encoderPalette(1))
        });
        writePng(blockDir + "/pattern_encoder_side.png", renderGrid(ENCODER_SIDE, encoderPalette(0)));
        writePng(blockDir + "/pattern_encoder_bottom.png", renderGrid(BASE_BOTTOM, bottomPalette(FLUIX_DARK)));

        // ---- 2. Gem Pattern Provider (Certus Teal + Antique Gold + AE2 Steel) ----
        writePng(blockDir + "/gem_pattern_provider_front_off.png", renderGrid(GEM_FRONT, gemPalette(false, 0)));
        writeAnimated(blockDir + "/gem_pattern_provider_front_on.png", SHIMMER_MCMETA, new BufferedImage[] {
            renderGrid(GEM_FRONT, gemPalette(true, 0)),
            renderGrid(GEM_FRONT, gemPalette(true, 1)),
            renderGrid(GEM_FRONT, gemPalette(true, 2)),
            renderGrid(GEM_FRONT, gemPalette(true, 3))
        });
        writePng(blockDir + "/gem_pattern_provider_top_off.png", renderGrid(GEM_TOP, gemPalette(false, 0)));
        writeAnimated(blockDir + "/gem_pattern_provider_top_on.png", SHIMMER_MCMETA, new BufferedImage[] {
            renderGrid(GEM_TOP, gemPalette(true, 0)),
            renderGrid(GEM_TOP, gemPalette(true, 1)),
            renderGrid(GEM_TOP, gemPalette(true, 2)),
            renderGrid(GEM_TOP, gemPalette(true, 3))
        });
        writePng(blockDir + "/gem_pattern_provider_side_off.png", renderGrid(GEM_SIDE, gemPalette(false, 0)));
        writeAnimated(blockDir + "/gem_pattern_provider_side_on.png", SHIMMER_MCMETA, new BufferedImage[] {
            renderGrid(GEM_SIDE, gemPalette(true, 0)),
            renderGrid(GEM_SIDE, gemPalette(true, 1)),
            renderGrid(GEM_SIDE, gemPalette(true, 2)),
            renderGrid(GEM_SIDE, gemPalette(true, 3))
        });
        writePng(blockDir + "/gem_pattern_provider_bottom.png", renderGrid(BASE_BOTTOM, bottomPalette(GOLD_MID)));

        // ---- 3. Infusion Pattern Provider (Amethyst + Liquid XP + AE2 Steel) ----
        writePng(blockDir + "/infusion_pattern_provider_front_off.png", renderGrid(INFUSION_FRONT_0, infusionPalette(false, 0)));
        writeAnimated(blockDir + "/infusion_pattern_provider_front_on.png", SHIMMER_MCMETA, new BufferedImage[] {
            renderGrid(INFUSION_FRONT_0, infusionPalette(true, 0)),
            renderGrid(INFUSION_FRONT_1, infusionPalette(true, 1)),
            renderGrid(INFUSION_FRONT_2, infusionPalette(true, 2)),
            renderGrid(INFUSION_FRONT_3, infusionPalette(true, 1))
        });
        writePng(blockDir + "/infusion_pattern_provider_top_off.png", renderGrid(INFUSION_TOP, infusionPalette(false, 0)));
        writeAnimated(blockDir + "/infusion_pattern_provider_top_on.png", SHIMMER_MCMETA, new BufferedImage[] {
            renderGrid(INFUSION_TOP, infusionPalette(true, 0)),
            renderGrid(INFUSION_TOP, infusionPalette(true, 1)),
            renderGrid(INFUSION_TOP, infusionPalette(true, 2)),
            renderGrid(INFUSION_TOP, infusionPalette(true, 1))
        });
        writePng(blockDir + "/infusion_pattern_provider_side_off.png", renderGrid(INFUSION_SIDE_0, infusionPalette(false, 0)));
        writeAnimated(blockDir + "/infusion_pattern_provider_side_on.png", SHIMMER_MCMETA, new BufferedImage[] {
            renderGrid(INFUSION_SIDE_0, infusionPalette(true, 0)),
            renderGrid(INFUSION_SIDE_1, infusionPalette(true, 1)),
            renderGrid(INFUSION_SIDE_2, infusionPalette(true, 2)),
            renderGrid(INFUSION_SIDE_3, infusionPalette(true, 3))
        });
        writePng(blockDir + "/infusion_pattern_provider_bottom.png", renderGrid(BASE_BOTTOM, bottomPalette(AME_MID)));
    }

    // --- Shared Steel Base Palette ---
    private static Map<Character, Integer> steelBase() {
        Map<Character, Integer> p = new HashMap<>();
        p.put('H', STEEL_HI);
        p.put('L', STEEL_ML);
        p.put('M', STEEL_MID);
        p.put('S', STEEL_SH);
        p.put('B', STEEL_BEVEL);
        p.put('R', STEEL_RECESS);
        p.put('O', OBS_MID);
        p.put('D', OBS_DEEP);
        p.put('K', OBS_RIM);
        return p;
    }

    private static Map<Character, Integer> bottomPalette(int rivetAccent) {
        Map<Character, Integer> p = steelBase();
        p.put('A', rivetAccent);
        return p;
    }

    private static Map<Character, Integer> encoderPalette(int phase) {
        Map<Character, Integer> p = steelBase();
        // Subtle breathe between phase 0, 1, 2
        int glowA = switch (phase) {
            case 1 -> mix(FLUIX_GLOW, FLUIX_CORE, 0.35F);
            case 2 -> mix(FLUIX_GLOW, FLUIX_CORE, 0.70F);
            default -> FLUIX_GLOW;
        };
        int glowB = switch (phase) {
            case 1 -> mix(FLUIX_MID, FLUIX_GLOW, 0.35F);
            case 2 -> mix(FLUIX_MID, FLUIX_GLOW, 0.65F);
            default -> FLUIX_MID;
        };
        p.put('F', FLUIX_DARK);
        p.put('f', FLUIX_DIM);
        p.put('P', glowB);
        p.put('G', glowA);
        p.put('W', phase == 2 ? 0xFFF2ECFF : FLUIX_CORE);
        return p;
    }

    private static Map<Character, Integer> gemPalette(boolean online, int phase) {
        Map<Character, Integer> p = steelBase();
        p.put('g', GOLD_HI);
        p.put('y', GOLD_MID);
        p.put('u', GOLD_DARK);
        p.put('v', GOLD_DEEP);
        if (!online) {
            p.put('t', TEAL_OFF);
            p.put('T', TEAL_DARK);
            p.put('C', TEAL_DARK);
            p.put('1', TEAL_OFF);
            p.put('2', TEAL_OFF);
            p.put('W', TEAL_DARK);
            p.put('r', GOLD_DARK);
            return p;
        }
        int wave1 = (phase == 0 || phase == 3) ? TEAL_GLOW : mix(TEAL_MID, TEAL_GLOW, 0.45F);
        int wave2 = (phase == 1 || phase == 2) ? TEAL_GLOW : mix(TEAL_MID, TEAL_GLOW, 0.45F);
        int center = switch (phase) {
            case 1 -> 0xFFE6FCFF;
            case 2 -> TEAL_CORE;
            default -> mix(TEAL_GLOW, TEAL_CORE, 0.55F);
        };
        p.put('t', TEAL_DARK);
        p.put('T', TEAL_MID);
        p.put('C', TEAL_GLOW);
        p.put('1', wave1);
        p.put('2', wave2);
        p.put('W', center);
        p.put('r', phase == 1 ? GOLD_HI : GOLD_MID);
        return p;
    }

    private static Map<Character, Integer> infusionPalette(boolean online, int phase) {
        Map<Character, Integer> p = steelBase();
        if (!online) {
            p.put('a', AME_OFF);
            p.put('A', AME_DARK);
            p.put('E', AME_DARK);
            p.put('W', AME_DARK);
            p.put('x', XP_OFF);
            p.put('X', XP_GLASS);
            p.put('e', XP_OFF);
            p.put('b', XP_GLASS);
            p.put('z', 0xFF335C30);
            return p;
        }
        int amePulse = switch (phase) {
            case 1 -> mix(AME_GLOW, AME_CORE, 0.35F);
            case 2 -> mix(AME_GLOW, AME_CORE, 0.65F);
            default -> AME_GLOW;
        };
        int xpPulse = (phase == 1 || phase == 2) ? mix(XP_MID, XP_HI, 0.35F) : XP_MID;
        p.put('a', AME_DARK);
        p.put('A', AME_MID);
        p.put('E', amePulse);
        p.put('W', phase == 2 ? 0xFFFFE4F8 : AME_CORE);
        p.put('x', XP_DARK);
        p.put('X', xpPulse);
        p.put('e', XP_HI);
        p.put('b', 0xFFD8FFC0);
        p.put('z', 0xFF98E88C); // glass glint over liquid XP
        return p;
    }

    // ------------------------------------------------------------------------------------------------------------
    // 16x16 Pixel-Art Grids (Exact 1-to-1 alignment with 3D model coordinates!)
    //   0..1 & 14..15 = AE2 Steel Outer Bezel Frame
    //   2 & 13        = Recessed Obsidian Collar
    //   3..12         = Recessed Core / Emissive Display

    private static final String[] BASE_BOTTOM = {
        "BHHHHHHHHHHHHHHB",
        "HLMLLMLLMLLMLLMS",
        "HMBBBBBBBBBBBBMS",
        "HLBSHHHHHHHHSBLS",
        "HLBHMMLMMLMMHBLS",
        "HLBHLMMMMMMLHBLS",
        "HLBHMAMMMAMMHBLS",
        "HLBHMMMMMMMMHBLS",
        "HLBHMMMMMMMMHBLS",
        "HLBHMAMMMAMMHBLS",
        "HLBHLMMMMMMLHBLS",
        "HLBHMMLMMLMMHBLS",
        "HLBSSSSSSSSSSBLS",
        "HMBBBBBBBBBBBBMS",
        "SMSSSSSSSSSSSSSB",
        "BSSSSSSSSSSSSSSB"
    };

    // Pattern Encoder Front:
    //   y=3..10, x=3..12 -> Emissive Arcane Fluix encoding display (2x2 input grid -> arrow -> encoded pattern card)
    //   y=11             -> Obsidian divider bar
    //   y=12..13, x=3..12 -> Emissive pattern intake slot bar
    private static final String[] ENCODER_FRONT = {
        "BHHHHHHHHHHHHHHB",
        "HFHLLMMMMMMLLHFB",
        "HLKKKKKKKKKKKKMS",
        "HMKDDDDDDDDDDKMS",
        "HLKDGfGDDDfPDKMS",
        "HMKDfffDfPWGPKMS",
        "HLKDGfGWWPGGPKMS",
        "HMKDfffDfPPfDKMS",
        "HLKDDDDDDDDDDKMS",
        "HMKDfPfGfPfDDKMS",
        "HLKDDDDDDDDDDKMS",
        "HMKOOOOOOOOOOKMS",
        "HLKDFPPGGPPFDKMS",
        "HMKDfFFFFFFfDKMS",
        "SFSSSSSSSSSSSSFB",
        "BSSSSSSSSSSSSSSB"
    };

    // Pattern Encoder Top:
    //   y=4..11, x=4..11 -> Emissive raised 0.25px Fluix encoding pad (crisp diamond pattern silhouette)
    private static final String[] ENCODER_TOP = {
        "BHHHHHHHHHHHHHHB",
        "HFHLLMMMMMMLLHFB",
        "HLKKKKKKKKKKKKMS",
        "HMKOOOOOOOOOOKMS",
        "HLKODDDGGDDDOKMS",
        "HMKODDGPGGDDOKMS",
        "HLKODGPDDPGDOKMS",
        "HMKDGPfWWfPGDKMS",
        "HLKDGPfWWfPGDKMS",
        "HMKODGPDDPGDOKMS",
        "HLKODDGPPGDDOKMS",
        "HMKODDDPPDDDOKMS",
        "HLKOOOOOOOOOOKMS",
        "HMBBBBBBBBBBBBMS",
        "SFSSSSSSSSSSSSFB",
        "BSSSSSSSSSSSSSSB"
    };

    // Pattern Encoder Side:
    //   Native AE2 steel panels + recessed dark vent louvers + subtle fluix power bar
    private static final String[] ENCODER_SIDE = {
        "BHHHHHHHHHHHHHHB",
        "HLMLLMMMMMMLLLMS",
        "HMLMMMMMMMMMMLMS",
        "HLMBBBBBBBBBBMLS",
        "HMBKOODDDDOOKBMS",
        "HLBKODFPPFDOKBLS",
        "HMBKODDDDDDOKBMS",
        "HLBKOSMMMMMSKBMS",
        "HMBKODDDDDDOKBMS",
        "HLBKOSMMMMMSKBMS",
        "HMBKODDDDDDOKBMS",
        "HLBKKKKKKKKKKBLS",
        "HMLBBBBBBBBBBMLS",
        "HMLMMMMMMMMMMLMS",
        "SMSSSSSSSSSSSSSB",
        "BSSSSSSSSSSSSSSB"
    };

    // Gem Pattern Provider Front:
    //   Corners (0..2, 13..15) = Antique Gold Brackets with gem rivets
    //   y=3..12, x=3..12       = Recessed 10x10 Certus Teal Pattern Matrix + crisp central faceted diamond
    private static final String[] GEM_FRONT = {
        "vggBHHHHHHHHBggv",
        "gyyHLLMMMMLLHyyu",
        "gyuBKKKyyKKKBuuv",
        "BHKKt1TTTT2tKKHB",
        "HMKt1TDDDDT2tKMS",
        "HLKTtDDyyDDtTKMS",
        "HMKTDDyWCyDDTKMS",
        "HLKTDyWWCTyDTKMS",
        "HMKTDyWCTTyDTKMS",
        "HLKTDDyTTyDDTKMS",
        "HMKTtDDDDDDtTKMS",
        "HLKt2TDDDDT1tKMS",
        "BHKKt2TTTT1tKKHB",
        "gyuBKKKyyKKKBuuv",
        "gyySSSSSSSSSSyyu",
        "vuuBSSSSSSSSBuuv"
    };

    // Gem Pattern Provider Top:
    //   Antique gold corner clamps + concentric AE2-style certus teal & gold pattern matrix
    private static final String[] GEM_TOP = {
        "vggBHHHHHHHHBggv",
        "gyyHLLMMMMLLHyyu",
        "gyuBKKKKKKKKBuuv",
        "BHKKtT1TT2TtKKHB",
        "HMKtTDtTTtDTtKMS",
        "HLKT1tDyyDt2TKMS",
        "HMKTTDyWWyDTTKMS",
        "HLKTTDWCCWDTTKMS",
        "HMKTTDWCCWDTTKMS",
        "HLKTTDyWWyDTTKMS",
        "HMKT2tDyyDt1TKMS",
        "HLKtTDtTTtDTtKMS",
        "BHKKtT2TT1TtKKHB",
        "gyuBKKKKKKKKBuuv",
        "gyySSSSSSSSSSyyu",
        "vuuBSSSSSSSSBuuv"
    };

    // Gem Pattern Provider Side:
    //   AE2 steel casing + antique gold corner trim + horizontal recessed Certus Teal conduit strip (y=6..9, x=3..12)
    private static final String[] GEM_SIDE = {
        "vggBHHHHHHHHBggv",
        "gyyHLLMMMMLLHyyu",
        "gyuMMMMMMMMMMuuv",
        "BHMLMMMMMMMMMLHB",
        "HMLMMBBBBBBMMLMS",
        "HLMBKKKKKKKKBMLS",
        "HMBKy1T2T1T2yKMS",
        "HLBKyT2WW1T2yKMS",
        "HMBKy2T1WW2TyKMS",
        "HLBKy2T1T2T1yKMS",
        "HMBKKKKKKKKKKBMS",
        "HMLMMBBBBBBMMLMS",
        "BHMLMMMMMMMMMLHB",
        "gyuMMMMMMMMMMuuv",
        "gyySSSSSSSSSSyyu",
        "vuuBSSSSSSSSBuuv"
    };

    // Infusion Pattern Provider Front (4 frames for subtle XP liquid bubbles):
    //   y=3..9, x=3..12  = Recessed Amethyst Arcane Rune Matrix (10x7, vertically centered!)
    //   y=10             = Steel/obsidian crossbar divider
    //   y=11..13, x=3..12 = Recessed Liquid XP Glass Gauge (10x3)
    private static final String[] INFUSION_FRONT_0 = {
        "BHHHHHHHHHHHHHHB",
        "HAHLLMMMMMMLLHAB",
        "HLKKKKKKKKKKKKMS",
        "HMKDaADDDDAaDKMS",
        "HLKDDAEWWEADDKMS",
        "HMKDAEWDDWEADKMS",
        "HLKDAEWXWEEADKMS",
        "HMKDAEWDDWEADKMS",
        "HLKDDAEWWEADDKMS",
        "HMKDaADDDDAaDKMS",
        "HMBSSSSSSSSSSBMS",
        "HLKxzXXeXXbXzxMS",
        "HMKxXXbXXXeXXxMS",
        "HLKxxXXXXXXXxxMS",
        "SASSSSSSSSSSSSAB",
        "BSSSSSSSSSSSSSSB"
    };

    private static final String[] INFUSION_FRONT_1 = {
        "BHHHHHHHHHHHHHHB",
        "HAHLLMMMMMMLLHAB",
        "HLKKKKKKKKKKKKMS",
        "HMKDaADDDDAaDKMS",
        "HLKDDAEWWEADDKMS",
        "HMKDAEWDDWEADKMS",
        "HLKDAEWeWEEADKMS",
        "HMKDAEWDDWEADKMS",
        "HLKDDAEWWEADDKMS",
        "HMKDaADDDDAaDKMS",
        "HMBSSSSSSSSSSBMS",
        "HLKxzXbXXXeXzxMS",
        "HMKxXXXeXbXXXxMS",
        "HLKxxXXXXXXXxxMS",
        "SASSSSSSSSSSSSAB",
        "BSSSSSSSSSSSSSSB"
    };

    private static final String[] INFUSION_FRONT_2 = {
        "BHHHHHHHHHHHHHHB",
        "HAHLLMMMMMMLLHAB",
        "HLKKKKKKKKKKKKMS",
        "HMKDaADDDDAaDKMS",
        "HLKDDAEWWEADDKMS",
        "HMKDAEWDDWEADKMS",
        "HLKDAEWXWEEADKMS",
        "HMKDAEWDDWEADKMS",
        "HLKDDAEWWEADDKMS",
        "HMKDaADDDDAaDKMS",
        "HMBSSSSSSSSSSBMS",
        "HLKxzXXXbXeXzxMS",
        "HMKxXeXXXXbXXxMS",
        "HLKxxXXXXXXXxxMS",
        "SASSSSSSSSSSSSAB",
        "BSSSSSSSSSSSSSSB"
    };

    private static final String[] INFUSION_FRONT_3 = {
        "BHHHHHHHHHHHHHHB",
        "HAHLLMMMMMMLLHAB",
        "HLKKKKKKKKKKKKMS",
        "HMKDaADDDDAaDKMS",
        "HLKDDAEWWEADDKMS",
        "HMKDAEWDDWEADKMS",
        "HLKDAEWeWEEADKMS",
        "HMKDAEWDDWEADKMS",
        "HLKDDAEWWEADDKMS",
        "HMKDaADDDDAaDKMS",
        "HMBSSSSSSSSSSBMS",
        "HLKxzXeXXbXXzxMS",
        "HMKxXXbXeXXXXxMS",
        "HLKxxXXXXXXXxxMS",
        "SASSSSSSSSSSSSAB",
        "BSSSSSSSSSSSSSSB"
    };

    // Infusion Pattern Provider Top:
    //   AE2 steel rim + recessed obsidian altar pad + 4 amethyst corner runes + central amethyst/XP conduit ring
    private static final String[] INFUSION_TOP = {
        "BHHHHHHHHHHHHHHB",
        "HAHLLMMMMMMLLHAB",
        "HLKKKKKKKKKKKKMS",
        "HMKDaADDDDAaDKMS",
        "HLKDAADEEAADAKMS",
        "HMKDDDEWWEDDDKMS",
        "HLKDDEWXXWEDDKMS",
        "HMKDDEWXeWEDDKMS",
        "HLKDDEWeXWEDDKMS",
        "HMKDDEWXXWEDDKMS",
        "HLKDDDEWWEDDDKMS",
        "HMKDAADEEAADAKMS",
        "HLKDaADDDDAaDKMS",
        "HMKOOOOOOOOOOKMS",
        "SASSSSSSSSSSSSAB",
        "BSSSSSSSSSSSSSSB"
    };

    // Infusion Pattern Provider Side (4 frames: rising bubbles inside the 3D recessed Liquid XP sight-glass window):
    //   x=5..10, y=3..12 = 6x10 vertical Liquid XP glass tank window (recessed 1px in 3D!)
    //   x=2, 13          = symmetrical amethyst rune inlays on the steel flank columns
    private static final String[] INFUSION_SIDE_0 = {
        "BHHHHHHHHHHHHHHB",
        "HLMLLMMMMMMLLLMS",
        "HMMLKKKKKKKKLMMS",
        "HLMBKzXXeXxKBMLS",
        "HMaBKxXXXbXKBaMS",
        "HLABKzXeXXXKBAMS",
        "HMBBKBSSSSBKBBMS",
        "HLMBKzXXXeXKBMLS",
        "HMABKxXbXXXKBAMS",
        "HLaBKBSSSSBKBaMS",
        "HLMBKzXXXXeKBMLS",
        "HMLBKxXeXbXKBMLS",
        "HLMBKxxXXxxKBMLS",
        "HMMLKKKKKKKKLMMS",
        "SMSSSSSSSSSSSSSB",
        "BSSSSSSSSSSSSSSB"
    };

    private static final String[] INFUSION_SIDE_1 = {
        "BHHHHHHHHHHHHHHB",
        "HLMLLMMMMMMLLLMS",
        "HMMLKKKKKKKKLMMS",
        "HLMBKzXXXbXKBMLS",
        "HMaBKxXeXXXKBaMS",
        "HLABKzXXXXeKBAMS",
        "HMBBKBSSSSBKBBMS",
        "HLMBKzXbXXXKBMLS",
        "HMABKxXXXXeKBAMS",
        "HLaBKBSSSSBKBaMS",
        "HLMBKzXeXbXKBMLS",
        "HMLBKxXXXXeKBMLS",
        "HLMBKxxXXxxKBMLS",
        "HMMLKKKKKKKKLMMS",
        "SMSSSSSSSSSSSSSB",
        "BSSSSSSSSSSSSSSB"
    };

    private static final String[] INFUSION_SIDE_2 = {
        "BHHHHHHHHHHHHHHB",
        "HLMLLMMMMMMLLLMS",
        "HMMLKKKKKKKKLMMS",
        "HLMBKzXeXXXKBMLS",
        "HMaBKxXXXXeKBaMS",
        "HLABKzXbXXXKBAMS",
        "HMBBKBSSSSBKBBMS",
        "HLMBKzXXXXeKBMLS",
        "HMABKxXeXbXKBAMS",
        "HLaBKBSSSSBKBaMS",
        "HLMBKzXXXbXKBMLS",
        "HMLBKxXeXXXKBMLS",
        "HLMBKxxXXxxKBMLS",
        "HMMLKKKKKKKKLMMS",
        "SMSSSSSSSSSSSSSB",
        "BSSSSSSSSSSSSSSB"
    };

    private static final String[] INFUSION_SIDE_3 = {
        "BHHHHHHHHHHHHHHB",
        "HLMLLMMMMMMLLLMS",
        "HMMLKKKKKKKKLMMS",
        "HLMBKzXXXXeKBMLS",
        "HMaBKxXbXXXKBaMS",
        "HLABKzXXeXXKBAMS",
        "HMBBKBSSSSBKBBMS",
        "HLMBKzXeXbXKBMLS",
        "HMABKxXXXeXKBAMS",
        "HLaBKBSSSSBKBaMS",
        "HLMBKzXbXXXKBMLS",
        "HMLBKxXXeXXKBMLS",
        "HLMBKxxXXxxKBMLS",
        "HMMLKKKKKKKKLMMS",
        "SMSSSSSSSSSSSSSB",
        "BSSSSSSSSSSSSSSB"
    };

    private static BufferedImage renderGrid(String[] grid, Map<Character, Integer> palette) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            String row = grid[y];
            if (row.length() != 16) {
                throw new IllegalArgumentException("Row " + y + " length " + row.length() + " != 16: " + row);
            }
            for (int x = 0; x < 16; x++) {
                char ch = row.charAt(x);
                Integer color = palette.get(ch);
                if (color == null) {
                    throw new IllegalArgumentException("Unknown palette key '" + ch + "' at (" + x + "," + y + ")");
                }
                img.setRGB(x, y, color);
            }
        }
        return img;
    }

    private static void writePng(String path, BufferedImage img) throws Exception {
        ImageIO.write(img, "png", new File(path));
        System.out.println("wrote " + path);
    }

    private static void writeAnimated(String path, String mcmeta, BufferedImage[] frames) throws Exception {
        BufferedImage strip = new BufferedImage(16, 16 * frames.length, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < frames.length; i++) {
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    strip.setRGB(x, i * 16 + y, frames[i].getRGB(x, y));
                }
            }
        }
        ImageIO.write(strip, "png", new File(path));
        Files.writeString(Path.of(path + ".mcmeta"), mcmeta, StandardCharsets.UTF_8);
        System.out.println("wrote " + path + " (" + frames.length + " frames + .mcmeta)");
    }

    // ------------------------------------------------------------------------------------------------------------
    // 16x16 Pattern Item Sprites (Preserve AE2 silver-steel casing; color inner screen, circuit traces, & crisp emblem)

    private static void generatePatternItems(BufferedImage blank, String itemDir) throws Exception {
        new File(itemDir).mkdirs();

        // 1. Gem Upgrade Pattern: AE2 silver-steel casing + sapphire/certus-teal glass screen + crisp gold up-arrow emblem
        pattern(blank, itemDir + "/gem_upgrade_pattern.png",
            0xFF2B6FA8, TEAL_MID, TEAL_GLOW, TEAL_CORE,
            0xFF5A6578, 0xFF7B879B,
            new String[] {
                "..#..",
                ".#@#.",
                "#@@@#",
                "..@..",
                "..$.." },
            0xFFFFE99C, GOLD_HI, GOLD_MID, 0xFF6B4D14);

        // 2. Gem Crush Pattern: AE2 silver-steel casing + warm amber/gold glass screen + crisp shatter/dust burst emblem
        pattern(blank, itemDir + "/gem_crush_pattern.png",
            0xFF8C4C16, 0xFFD4842A, 0xFFF2B857, 0xFFFFF0C2,
            0xFF6B5A4C, 0xFF8C7866,
            new String[] {
                "$...$",
                ".@#@.",
                "..#..",
                ".@.@.",
                "$...$" },
            0xFFFFF5D4, 0xFFF0B446, 0xFFB86A1E, 0xFF5C3310);

        // 3. Infusion Pattern: AE2 silver-steel casing + liquid XP emerald glass screen + crisp amethyst/XP rune-orb emblem
        pattern(blank, itemDir + "/infusion_pattern.png",
            0xFF27631D, XP_DARK, XP_MID, XP_HI,
            0xFF63526B, 0xFF876E91,
            new String[] {
                ".#@#.",
                "#...$",
                "@.!.@",
                "$...@",
                ".@$@." },
            AME_CORE, AME_GLOW, AME_MID, 0xFF54224A, XP_HI);
    }

    private static void pattern(BufferedImage blank, String out,
        int glassDark, int glassMid, int glassBright, int glassSpec,
        int circuitDark, int circuitBright,
        String[] glyph, int glyphHi, int glyphMid, int glyphDark, int glyphShadow) throws Exception {
        pattern(blank, out, glassDark, glassMid, glassBright, glassSpec,
            circuitDark, circuitBright, glyph, glyphHi, glyphMid, glyphDark, glyphShadow, glyphHi);
    }

    private static void pattern(BufferedImage blank, String out,
        int glassDark, int glassMid, int glassBright, int glassSpec,
        int circuitDark, int circuitBright,
        String[] glyph, int glyphHi, int glyphMid, int glyphDark, int glyphShadow, int glyphSpecial) throws Exception {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int c = blank.getRGB(x, y);
                if ((c >>> 24) == 0) {
                    continue;
                }
                int rgb = c & 0x00FFFFFF;
                int outColor;
                if (rgb == 0x7DA9D2) {
                    outColor = glassMid;
                } else if (rgb == 0x9CD3FF) {
                    outColor = glassBright;
                } else if (rgb == 0xDAFFFF) {
                    outColor = glassSpec;
                } else if ((rgb == 0x413F54 || rgb == 0x4D4D67) && isInteriorCircuitDot(blank, x, y)) {
                    // Clean metallic background under the emblem so interior circuit dots don't clutter it
                    outColor = (x + y) % 2 == 0 ? 0xFFBCC2CF : 0xFFAAB1C0;
                } else if (rgb == 0x413F54 || rgb == 0x4D4D67) {
                    // Preserve clean dark-titanium AE2 outline
                    outColor = rgb == 0x413F54 ? 0xFF2F3342 : 0xFF42475B;
                } else {
                    // Keep AE2's clean silver-steel metallic casing
                    outColor = mix(c, 0xFF9EA6B8, 0.12F);
                }
                img.setRGB(x, y, outColor);
            }
        }

        // Subtle 1px drop shadow directly below emblem pixels only (crisp, never muddy)
        int ox = 8;
        int oy = 6;
        for (int gy = 0; gy < 5; gy++) {
            for (int gx = 0; gx < 5; gx++) {
                if (glyph[gy].charAt(gx) == '.') {
                    continue;
                }
                int x = ox + gx;
                int y = oy + gy + 1;
                if (y < 16 && (img.getRGB(x, y) >>> 24) != 0 && isInteriorCircuitDot(blank, x, y)) {
                    img.setRGB(x, y, mix(img.getRGB(x, y), glyphShadow, 0.72F));
                }
            }
        }
        // Draw crisp emblem pixels
        for (int gy = 0; gy < 5; gy++) {
            for (int gx = 0; gx < 5; gx++) {
                char ch = glyph[gy].charAt(gx);
                if (ch == '.') {
                    continue;
                }
                int col = switch (ch) {
                    case '#' -> glyphHi;
                    case '@' -> glyphMid;
                    case '$' -> glyphDark;
                    case '!' -> glyphSpecial;
                    default -> glyphMid;
                };
                img.setRGB(ox + gx, oy + gy, col);
            }
        }
        // Subtle 1px dark inner bevel on top-left corner of glass screen + subtle colored accent dot at top apex
        img.setRGB(2, 7, glassDark);
        img.setRGB(7, 4, circuitBright);
        img.setRGB(8, 4, circuitDark);

        ImageIO.write(img, "png", new File(out));
        System.out.println("wrote " + out);
    }

    private static boolean isInteriorCircuitDot(BufferedImage blank, int x, int y) {
        if (x <= 0 || y <= 0 || x >= 15 || y >= 15) {
            return false;
        }
        // Outer outline pixels touch transparent space; interior circuit dots do not
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if ((blank.getRGB(x + dx, y + dy) >>> 24) == 0) {
                    return false;
                }
            }
        }
        return true;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Color helpers

    private static int rgb(int r, int g, int b) {
        return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return rgb(r, g, bl);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Logo & CurseForge Icon

    private static final Map<Character, String[]> FONT = new HashMap<>();

    static {
        FONT.put('A', new String[] { ".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#" });
        FONT.put('P', new String[] { "####.", "#...#", "#...#", "####.", "#....", "#....", "#...." });
        FONT.put('O', new String[] { ".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###." });
        FONT.put('T', new String[] { "#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.." });
        FONT.put('H', new String[] { "#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#" });
        FONT.put('E', new String[] { "#####", "#....", "#....", "####.", "#....", "#....", "#####" });
        FONT.put('I', new String[] { "###", ".#.", ".#.", ".#.", ".#.", ".#.", "###" });
        FONT.put('C', new String[] { ".####", "#....", "#....", "#....", "#....", "#....", ".####" });
        FONT.put('U', new String[] { "#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###." });
        FONT.put('M', new String[] { "#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#" });
        FONT.put('N', new String[] { "#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#" });
        FONT.put('2', new String[] { ".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####" });
        FONT.put(' ', new String[] { "..", "..", "..", "..", "..", "..", ".." });
    }

    private static int textWidth(String text, int gap) {
        int w = 0;
        for (char ch : text.toCharArray()) {
            w += FONT.get(ch)[0].length() + gap;
        }
        return w - gap;
    }

    private static boolean[][] textMask(String text, int gap) {
        int w = textWidth(text, gap);
        boolean[][] mask = new boolean[7][w];
        int cx = 0;
        for (char ch : text.toCharArray()) {
            String[] g = FONT.get(ch);
            for (int y = 0; y < 7; y++) {
                for (int x = 0; x < g[y].length(); x++) {
                    if (g[y].charAt(x) == '#') {
                        mask[y][cx + x] = true;
                    }
                }
            }
            cx += g[0].length() + gap;
        }
        return mask;
    }

    private static void logoScene(String out, String blockDir, String itemDir) throws Exception {
        Random rnd = new Random(26);
        int W = 160;
        int H = 160;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);

        // Background: Apotheotic obsidian panel with subtle arcane fluix / certus radial glow
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                if (corner(x, y, W, H, 6)) {
                    continue;
                }
                float dx = (x - 80) / 82F;
                float dy = (y - 52) / 72F;
                float glow = Math.max(0, 1 - (dx * dx + dy * dy));
                int r = (int) (0x17 + 0x26 * glow * glow);
                int g = (int) (0x16 + 0x16 * glow);
                int b = (int) (0x24 + 0x3A * glow * glow);
                if (((x + y) & 1) == 0 && glow > 0.2F && glow < 0.8F) {
                    r += 3;
                    b += 5;
                }
                img.setRGB(x, y, rgb(r, g, b));
            }
        }
        frame(img, W, H);
        for (int i = 0; i < 36; i++) {
            int x = 6 + rnd.nextInt(W - 12);
            int y = 6 + rnd.nextInt(92);
            int c = rnd.nextBoolean() ? TEAL_GLOW : FLUIX_GLOW;
            img.setRGB(x, y, mix(img.getRGB(x, y), c, 0.45F + rnd.nextFloat() * 0.45F));
        }

        // Isometric trio: Pattern Encoder (left), Infusion Provider (right), Gem Provider (front center)
        shadow(img, 30, 86, 18, 3);
        shadow(img, 130, 86, 18, 3);
        shadow(img, 80, 90, 34, 5);
        isoCube(img, blockDir + "/pattern_encoder_top.png", blockDir + "/pattern_encoder_front.png", blockDir + "/pattern_encoder_side.png", 30, 54, 1);
        isoCube(img, blockDir + "/infusion_pattern_provider_top_on.png", blockDir + "/infusion_pattern_provider_front_on.png", blockDir + "/infusion_pattern_provider_side_on.png", 130, 54, 1);
        isoCube(img, blockDir + "/gem_pattern_provider_top_on.png", blockDir + "/gem_pattern_provider_front_on.png", blockDir + "/gem_pattern_provider_side_on.png", 80, 24, 2);

        // Floating refined pattern sprites & gems
        sprite(img, itemDir + "/gem_upgrade_pattern.png", 14, 22, 1);
        sprite(img, itemDir + "/infusion_pattern.png", 130, 22, 1);
        sprite(img, itemDir + "/gem_crush_pattern.png", 72, 4, 1);
        gem(img, 44, 12, TEAL_MID);
        gem(img, 108, 10, AME_MID);
        gem(img, 12, 46, XP_MID);
        gem(img, 140, 44, GOLD_MID);
        sparkle(img, 36, 30);
        sparkle(img, 124, 32);
        sparkle(img, 96, 6);
        sparkle(img, 60, 10);

        // Title
        drawStoneText(img, "APOTHEOTIC", W / 2, 104, 2, 3, rnd);
        drawGoldText(img, "AE2 AUTOMATION", W / 2, 129);

        int k = 4;
        BufferedImage big = new BufferedImage(W * k, H * k, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < H * k; y++) {
            for (int x = 0; x < W * k; x++) {
                big.setRGB(x, y, img.getRGB(x / k, y / k));
            }
        }
        ImageIO.write(big, "png", new File(out));
        System.out.println("wrote " + out);
    }

    private static boolean corner(int x, int y, int w, int h, int r) {
        int cx = x < r ? r : x >= w - r ? w - r - 1 : x;
        int cy = y < r ? r : y >= h - r ? h - r - 1 : y;
        int dx = x - cx;
        int dy = y - cy;
        return dx * dx + dy * dy > r * r;
    }

    private static void frame(BufferedImage img, int w, int h) {
        boolean[][] solid = new boolean[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                solid[y][x] = (img.getRGB(x, y) >>> 24) != 0;
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (!solid[y][x]) {
                    continue;
                }
                boolean edge = x == 0 || y == 0 || x == w - 1 || y == h - 1 || !solid[y - 1][x] || !solid[y + 1][x] || !solid[y][x - 1]
                    || !solid[y][x + 1];
                boolean inner = !edge && (x <= 1 || y <= 1 || x >= w - 2 || y >= h - 2 || !solid[y - 2][x] || !solid[y + 2][x]
                    || !solid[y][x - 2] || !solid[y][x + 2]);
                if (edge) {
                    img.setRGB(x, y, 0xFF0E0D16);
                } else if (inner) {
                    img.setRGB(x, y, y < h / 2 ? FLUIX_MID : TEAL_MID);
                }
            }
        }
    }

    private static float cubeGain = 1F;

    /** Renders the top 16x16 frame of top/front/side textures as a crisp inventory-style isometric cube. */
    private static void isoCube(BufferedImage img, String topFile, String leftFile, String rightFile, int cx, int ty, int a) throws Exception {
        BufferedImage top = ImageIO.read(new File(topFile));
        BufferedImage left = ImageIO.read(new File(leftFile));
        BufferedImage right = ImageIO.read(new File(rightFile));
        int n = 16;
        boolean[][] solid = new boolean[img.getHeight()][img.getWidth()];
        for (int sy = ty - 1; sy < ty + 2 * n * a + 1; sy++) {
            for (int sx = cx - n * a - 1; sx < cx + n * a + 1; sx++) {
                if (sx < 0 || sy < 0 || sx >= img.getWidth() || sy >= img.getHeight()) {
                    continue;
                }
                double px = sx + 0.5;
                double py = sy + 0.5;
                double X = (px - cx) / a;
                double Y = (py - ty) * 2 / a;
                double u = (X + Y) / 2;
                double v = (Y - X) / 2;
                int color = 0;
                if (u >= 0 && v >= 0 && u < n && v < n) {
                    color = darken(top.getRGB((int) u, (int) v), cubeGain);
                } else if (px < cx) {
                    double s = (px - cx + n * a) / a;
                    double t = (py - ty - n * a / 2.0 - s * a / 2) / a;
                    if (s >= 0 && s < n && t >= 0 && t < n) {
                        color = darken(left.getRGB((int) s, (int) t), 0.90F * cubeGain);
                    }
                } else {
                    double s = (px - cx) / a;
                    double t = (py - ty - n * a + s * a / 2) / a;
                    if (s >= 0 && s < n && t >= 0 && t < n) {
                        color = darken(right.getRGB((int) s, (int) t), 0.72F * cubeGain);
                    }
                }
                if ((color >>> 24) != 0) {
                    img.setRGB(sx, sy, color | 0xFF000000);
                    solid[sy][sx] = true;
                }
            }
        }
        outline(img, solid, 0xFF0C0B14);
    }

    private static int darken(int c, float k) {
        if ((c >>> 24) == 0) {
            return 0;
        }
        return rgb((int) (((c >> 16) & 0xFF) * k), (int) (((c >> 8) & 0xFF) * k), (int) ((c & 0xFF) * k));
    }

    private static void shadow(BufferedImage img, int cx, int cy, int rx, int ry) {
        for (int y = cy - ry; y <= cy + ry; y++) {
            for (int x = cx - rx; x <= cx + rx; x++) {
                float dx = (x - cx) / (float) rx;
                float dy = (y - cy) / (float) ry;
                if (dx * dx + dy * dy <= 1) {
                    img.setRGB(x, y, mix(img.getRGB(x, y), 0xFF000000, 0.45F));
                }
            }
        }
    }

    private static void sprite(BufferedImage img, String file, int x0, int y0, int scale) throws Exception {
        BufferedImage s = ImageIO.read(new File(file));
        boolean[][] solid = new boolean[img.getHeight()][img.getWidth()];
        for (int y = 0; y < 16 * scale; y++) {
            for (int x = 0; x < 16 * scale; x++) {
                int c = s.getRGB(x / scale, y / scale);
                if ((c >>> 24) != 0) {
                    img.setRGB(x0 + x, y0 + y, c);
                    solid[y0 + y][x0 + x] = true;
                }
            }
        }
        outline(img, solid, 0xFF0C0B14);
    }

    private static void sparkle(BufferedImage img, int x, int y) {
        img.setRGB(x, y, 0xFFFFFFFF);
        img.setRGB(x - 1, y, TEAL_GLOW);
        img.setRGB(x + 1, y, TEAL_GLOW);
        img.setRGB(x, y - 1, TEAL_GLOW);
        img.setRGB(x, y + 1, TEAL_GLOW);
    }

    private static void drawStoneText(BufferedImage img, String text, int centerX, int oy, int s, int depth, Random rnd) {
        int W = img.getWidth();
        int H = img.getHeight();
        boolean[][] mask = textMask(text, 2);
        int ox = centerX - mask[0].length * s / 2 - 1;
        boolean[][] face = new boolean[H][W];
        for (int y = 0; y < 7; y++) {
            for (int x = 0; x < mask[0].length; x++) {
                if (mask[y][x]) {
                    for (int dy = 0; dy < s; dy++) {
                        for (int dx = 0; dx < s; dx++) {
                            face[oy + y * s + dy][ox + x * s + dx] = true;
                        }
                    }
                }
            }
        }
        boolean[][] solid = new boolean[H][W];
        for (int d = depth; d >= 1; d--) {
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    if (face[y][x] && y + d < H && x + d / 2 < W) {
                        int yy = y + d;
                        int xx = x + d / 2;
                        if (!face[yy][xx]) {
                            int g = 0x36 - d * 3 + rnd.nextInt(7);
                            img.setRGB(xx, yy, rgb(g, g + 2, g + 8));
                        }
                        solid[yy][xx] = true;
                    }
                }
            }
        }
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                if (!face[y][x]) {
                    continue;
                }
                solid[y][x] = true;
                int g = 0x84 + rnd.nextInt(4) * 6 - 12;
                if (rnd.nextInt(10) == 0) {
                    g -= 22;
                }
                boolean topEdge = !face[y - 1][x];
                boolean leftEdge = !face[y][x - 1];
                boolean bottomEdge = !face[y + 1][x];
                if (topEdge || leftEdge) {
                    g += 34;
                } else if (bottomEdge) {
                    g -= 24;
                }
                img.setRGB(x, y, rgb(g, g + 4, g + 12));
            }
        }
        outline(img, solid, 0xFF0A0912);
    }

    private static void drawGoldText(BufferedImage img, String text, int centerX, int y0) {
        boolean[][] mask = textMask(text, 1);
        int w = mask[0].length;
        int x0 = centerX - w / 2;
        boolean[][] solid = new boolean[img.getHeight()][img.getWidth()];
        for (int y = 0; y < 7; y++) {
            for (int x = 0; x < w; x++) {
                if (mask[y][x]) {
                    img.setRGB(x0 + x + 1, y0 + y + 1, GOLD_DEEP);
                    solid[y0 + y][x0 + x] = true;
                    solid[y0 + y + 1][x0 + x + 1] = true;
                }
            }
        }
        outline(img, solid, 0xFF0E0D16);
        for (int y = 0; y < 7; y++) {
            for (int x = 0; x < w; x++) {
                if (mask[y][x]) {
                    img.setRGB(x0 + x, y0 + y, y < 3 ? GOLD_HI : GOLD_MID);
                }
            }
        }
        gem(img, x0 - 13, y0 - 1, TEAL_MID);
        gem(img, x0 + w + 4, y0 - 1, AME_MID);
    }

    private static void icon(String out, String blockDir) throws Exception {
        int W = 40;
        int H = 40;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                if (corner(x, y, W, H, 3)) {
                    continue;
                }
                float dx = (x - 18) / 22F;
                float dy = (y - 18) / 22F;
                float glow = Math.max(0, 1 - (dx * dx + dy * dy));
                float t = y / (float) H;
                int r = (int) (0x4A * (1 - t) + 0x1A * t + 0x36 * glow);
                int g = (int) (0x2A * (1 - t) + 0x58 * t + 0x22 * glow);
                int b = (int) (0x8A * (1 - t) + 0x7A * t + 0x34 * glow);
                img.setRGB(x, y, rgb(r, g, b));
            }
        }
        frame(img, W, H);
        cubeGain = 1.15F;
        isoCube(img, blockDir + "/gem_pattern_provider_top_on.png", blockDir + "/gem_pattern_provider_front_on.png", blockDir + "/gem_pattern_provider_side_on.png", 18, 4, 1);
        cubeGain = 1F;
        bigGem(img, 24, 23);
        sparkle(img, 33, 7);
        sparkle(img, 6, 30);
        img.setRGB(9, 7, TEAL_GLOW);
        img.setRGB(31, 35, FLUIX_GLOW);
        int k = 10;
        BufferedImage big = new BufferedImage(W * k, H * k, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < H * k; y++) {
            for (int x = 0; x < W * k; x++) {
                big.setRGB(x, y, img.getRGB(x / k, y / k));
            }
        }
        ImageIO.write(big, "png", new File(out));
        System.out.println("wrote " + out);
    }

    private static void bigGem(BufferedImage img, int x0, int y0) {
        String[] shape = {
            "...#######...",
            "..#LLWLLMM#..",
            ".#LLWWLMMMD#.",
            "#LLWLLMMMMDD#",
            "#LWLLMMMMMDD#",
            "#LLLMMMMMDDD#",
            ".#LMMMMMDDD#.",
            "..#MMMMMDD#..",
            "...#MMMDD#...",
            "....#MMD#....",
            ".....#D#.....",
            "......#......" };
        int color = AME_MID;
        for (int y = 0; y < shape.length; y++) {
            for (int x = 0; x < shape[y].length(); x++) {
                int c = switch (shape[y].charAt(x)) {
                    case '#' -> 0xFF0E0D16;
                    case 'W' -> 0xFFFFFFFF;
                    case 'L' -> AME_GLOW;
                    case 'M' -> color;
                    case 'D' -> AME_DARK;
                    default -> 0;
                };
                if (c != 0) {
                    img.setRGB(x0 + x, y0 + y, c);
                }
            }
        }
    }

    private static void outline(BufferedImage img, boolean[][] solid, int color) {
        int h = solid.length;
        int w = solid[0].length;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (solid[y][x]) {
                    continue;
                }
                boolean near = false;
                for (int dy = -1; dy <= 1 && !near; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int yy = y + dy;
                        int xx = x + dx;
                        if (yy >= 0 && yy < h && xx >= 0 && xx < w && solid[yy][xx]) {
                            near = true;
                            break;
                        }
                    }
                }
                if (near) {
                    img.setRGB(x, y, color);
                }
            }
        }
    }

    private static void gem(BufferedImage img, int x0, int y0, int color) {
        String[] shape = {
            "..#####..",
            ".#LLLLM#.",
            "#LLWLMMD#",
            "#LWLMMMD#",
            "#LLMMMDD#",
            ".#MMMDD#.",
            "..#MMD#..",
            "...#D#...",
            "....#...." };
        for (int y = 0; y < shape.length; y++) {
            for (int x = 0; x < shape[y].length(); x++) {
                char ch = shape[y].charAt(x);
                int c = switch (ch) {
                    case '#' -> 0xFF101018;
                    case 'W' -> 0xFFFFFFFF;
                    case 'L' -> mix(color, 0xFFFFFFFF, 0.45F);
                    case 'M' -> color;
                    case 'D' -> mix(color, 0xFF000000, 0.45F);
                    default -> 0;
                };
                if (c != 0) {
                    img.setRGB(x0 + x, y0 + y, c);
                }
            }
        }
    }

    /** Writes enlarged nearest-neighbor contact sheets for visual inspection. */
    private static void preview(String dir, String blockDir, String itemDir) throws Exception {
        new File(dir).mkdirs();
        int z = 8;

        // Pattern items contact sheet (3x 16x16 zoomed 12x)
        String[] itemNames = { "gem_upgrade_pattern", "gem_crush_pattern", "infusion_pattern" };
        int iz = 12;
        BufferedImage itemSheet = new BufferedImage(itemNames.length * (16 * iz + 12) + 12, 16 * iz + 24, BufferedImage.TYPE_INT_ARGB);
        fillBg(itemSheet, 0xFF20222A);
        for (int i = 0; i < itemNames.length; i++) {
            BufferedImage im = ImageIO.read(new File(itemDir + "/" + itemNames[i] + ".png"));
            blitZoom(itemSheet, im, 12 + i * (16 * iz + 12), 12, iz, 16, true);
        }
        ImageIO.write(itemSheet, "png", new File(dir + "/patterns_preview.png"));

        // Block textures contact sheet (3 rows x 7 cols, top 16x16 frame zoomed 8x)
        String[][] rows = {
            { "pattern_encoder_front", "pattern_encoder_top", "pattern_encoder_side", "pattern_encoder_bottom" },
            { "gem_pattern_provider_front_off", "gem_pattern_provider_front_on", "gem_pattern_provider_top_off", "gem_pattern_provider_top_on", "gem_pattern_provider_side_off", "gem_pattern_provider_side_on", "gem_pattern_provider_bottom" },
            { "infusion_pattern_provider_front_off", "infusion_pattern_provider_front_on", "infusion_pattern_provider_top_off", "infusion_pattern_provider_top_on", "infusion_pattern_provider_side_off", "infusion_pattern_provider_side_on", "infusion_pattern_provider_bottom" }
        };
        int cell = 16 * z;
        int pad = 10;
        BufferedImage blockSheet = new BufferedImage(7 * (cell + pad) + pad, 3 * (cell + pad) + pad, BufferedImage.TYPE_INT_ARGB);
        fillBg(blockSheet, 0xFF181A22);
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length; c++) {
                BufferedImage im = ImageIO.read(new File(blockDir + "/" + rows[r][c] + ".png"));
                blitZoom(blockSheet, im, pad + c * (cell + pad), pad + r * (cell + pad), z, 16, false);
            }
        }
        ImageIO.write(blockSheet, "png", new File(dir + "/blocks_preview.png"));
    }

    private static void fillBg(BufferedImage img, int color) {
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                img.setRGB(x, y, color);
            }
        }
    }

    private static void blitZoom(BufferedImage dst, BufferedImage src, int ox, int oy, int zoom, int size, boolean checker) {
        for (int y = 0; y < size * zoom; y++) {
            for (int x = 0; x < size * zoom; x++) {
                int c = src.getRGB(x / zoom, y / zoom);
                if ((c >>> 24) == 0) {
                    if (checker) {
                        c = ((x / zoom + y / zoom) % 2 == 0) ? 0xFF565B68 : 0xFF474C58;
                    } else {
                        continue;
                    }
                }
                dst.setRGB(ox + x, oy + y, c);
            }
        }
    }
}
