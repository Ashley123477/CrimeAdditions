package com.ashley.questcompat.mixin;
import com.ashley.questcompat.SecretTask;
import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftbquests.quest.task.Task;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(value=Task.class,remap=false)
public abstract class TaskMixin implements SecretTask {
    @Unique private boolean crimequests$secret;
    public boolean crimequests$secret(){return crimequests$secret;}
    @Inject(method="readData",at=@At("TAIL"))private void read(CompoundTag n,HolderLookup.Provider p,CallbackInfo ci){crimequests$secret=n.getBoolean("secret");}
    @Inject(method="writeData",at=@At("TAIL"))private void write(CompoundTag n,HolderLookup.Provider p,CallbackInfo ci){if(crimequests$secret)n.putBoolean("secret",true);}
    @Inject(method="writeNetData",at=@At("TAIL"))private void writeNet(RegistryFriendlyByteBuf b,CallbackInfo ci){b.writeBoolean(crimequests$secret);}
    @Inject(method="readNetData",at=@At("TAIL"))private void readNet(RegistryFriendlyByteBuf b,CallbackInfo ci){crimequests$secret=b.readBoolean();}
    @Inject(method="fillConfigGroup",at=@At("TAIL"))private void config(ConfigGroup c,CallbackInfo ci){c.addBool("secret",crimequests$secret,v->crimequests$secret=v,false).setNameKey("crimequestaddons.config.secret");}
}
