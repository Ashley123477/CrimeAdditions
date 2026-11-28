package com.ashley.questcompat;
import net.neoforged.neoforge.common.ModConfigSpec;
public final class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER=new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue CURSOR_ZOOM=BUILDER.comment("Centre questbook zoom on the cursor.").define("mouse_zoom",false);
    public static final ModConfigSpec SPEC=BUILDER.build();
}
