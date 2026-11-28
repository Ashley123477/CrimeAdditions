package com.ashley.crimeadditions.compat.vending;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;

/** One dispense sound per listening client, across all machines; never restart or queue it. */
public final class VendingAudio {
    private static SoundInstance playing;
    public static boolean play(BlockPos pos) {
        var manager=Minecraft.getInstance().getSoundManager();
        if(playing!=null&&manager.isActive(playing))return false;
        playing=new SimpleSoundInstance(VendingTrading.DISPENSE.get(),SoundSource.BLOCKS,0.8F,1F,
                SoundInstance.createUnseededRandom(),pos.getX()+0.5,pos.getY()+1.0,pos.getZ()+0.5);
        manager.play(playing);
        return true;
    }
    private VendingAudio() {}
}
