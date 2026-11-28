package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.registry.ModItems;
import java.lang.reflect.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.gametest.*;

/** Optional integration exercises IE itself, using a fixture excluded from the release jar. */
@GameTestHolder(CrimeAdditions.MODID)
@PrefixGameTestTemplate(false)
public class CounterfeitMoldTests {
    private static final String API = "blusunrize.immersiveengineering.api.multiblocks.blocks.env.";
    private static final String LOGIC = "blusunrize.immersiveengineering.common.blocks.multiblocks.logic.MetalPressLogic";

    @GameTest(template = "empty")
    public static void nativePressInstallProcessReuseReloadRemove(GameTestHelper h) throws Exception {
        if (!ModList.get().isLoaded("immersiveengineering")) throw new IllegalStateException("Missing IE prerequisite was not filtered");
        var holder = h.getLevel().getRecipeManager().byKey(CrimeAdditions.id("test_only/counterfeit_press")).orElseThrow();
        var recipe = holder.value();
        var recipeClass = Class.forName("blusunrize.immersiveengineering.api.crafting.MetalPressRecipe");
        var mold = ModItems.COUNTERFEIT_MONEY_PRESS.get().getDefaultInstance();
        h.assertTrue(recipeClass.isInstance(recipe), "Current IE serializer decoded fixture");
        h.assertTrue(recipeClass.getField("mold").get(recipe) == mold.getItem(), "Recipe-defined mold identity");
        var valid = recipeClass.getMethod("isValidMold", Level.class, ItemStack.class);
        h.assertTrue((boolean) valid.invoke(null, h.getLevel(), mold), "IE accepts custom mold");
        h.assertTrue(!(boolean) valid.invoke(null, h.getLevel(), new ItemStack(Items.PAPER)), "IE rejects unrelated item");
        var find = recipeClass.getMethod("findRecipe", ItemStack.class, ItemStack.class, Level.class);
        h.assertTrue(find.invoke(null, mold, new ItemStack(ModItems.DRY_UNPRESSED_BILL.get()), h.getLevel()) != null, "Native recipe lookup");
        h.assertTrue(find.invoke(null, mold, new ItemStack(ModItems.WET_BILL.get()), h.getLevel()) == null, "Wet bill cannot skip drying");

        var output = new ItemStackHandler(1);
        var initialType = Class.forName(API + "IInitialMultiblockContext");
        var initial = proxy(initialType, (p, m, args) -> switch (m.getName()) {
            case "getMarkDirtyRunnable", "getSyncRunnable", "getBlockUpdateRunnable" -> (Runnable) () -> {};
            case "levelSupplier" -> (Supplier<Level>) h::getLevel;
            case "getCapabilityAt" -> (Supplier<Object>) () -> output;
            default -> throw new UnsupportedOperationException(m.toString());
        });
        var stateType = Class.forName(LOGIC + "$State");
        var state = stateType.getConstructor(initialType).newInstance(initial);
        var levelType = Class.forName(API + "IMultiblockLevel");
        var level = proxy(levelType, (p, m, args) -> switch (m.getName()) {
            case "getRawLevel" -> h.getLevel();
            case "toAbsolute" -> args[0] instanceof BlockPos pos ? h.absolutePos(pos) : args[0];
            case "getBlockState" -> h.getLevel().getBlockState(h.absolutePos((BlockPos) args[0]));
            case "getBlockEntity" -> h.getLevel().getBlockEntity(h.absolutePos((BlockPos) args[0]));
            default -> throw new UnsupportedOperationException(m.toString());
        });
        var contextType = Class.forName(API + "IMultiblockContext");
        var context = proxy(contextType, (p, m, args) -> switch (m.getName()) {
            case "getState" -> state;
            case "getLevel" -> level;
            case "markMasterDirty", "requestMasterBESync" -> null;
            default -> throw new UnsupportedOperationException(m.toString());
        });
        var logicType = Class.forName(LOGIC);
        var logic = logicType.getConstructor().newInstance();
        var player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, mold.copy());
        var click = logicType.getMethod("click", contextType, BlockPos.class,
                net.minecraft.world.entity.player.Player.class, InteractionHand.class, BlockHitResult.class, boolean.class);
        var hit = new BlockHitResult(Vec3.ZERO, Direction.UP, BlockPos.ZERO, false);
        click.invoke(logic, context, BlockPos.ZERO, player, InteractionHand.MAIN_HAND, hit, false);
        var installedField = stateType.getField("mold");
        h.assertTrue(player.getMainHandItem().isEmpty() && ((ItemStack) installedField.get(state)).is(mold.getItem()), "Same native click path installs mold");

        // Feed IE's actual input capability and advance its actual processor twice.
        var inputField = stateType.getDeclaredField("inputCap");
        inputField.setAccessible(true);
        var input = (net.neoforged.neoforge.items.IItemHandler) inputField.get(state);
        var processor = stateType.getField("processor").get(state);
        var tick = java.util.Arrays.stream(processor.getClass().getMethods())
                .filter(m -> m.getName().equals("tickServer")).findFirst().orElseThrow();
        var energy = (IEnergyStorage) stateType.getMethod("getEnergy").invoke(state);
        energy.receiveEnergy(16000, false);
        for (int run = 0; run < 2; run++) {
            h.assertTrue(input.insertItem(0, new ItemStack(ModItems.DRY_UNPRESSED_BILL.get()), false).isEmpty(), "Native press accepts input");
            for (int i = 0; i < 100; i++) tick.invoke(processor, state, level, true);
            var installed = (ItemStack) installedField.get(state);
            h.assertTrue(installed.is(mold.getItem()) && installed.getCount() == 1, "Mold remains after completed pressing");
            h.assertTrue(output.getStackInSlot(0).is(ModItems.PRESSED_BILL.get()) && output.getStackInSlot(0).getCount() == run + 1, "Native press produces bill");
        }
        h.assertTrue(!input.insertItem(0, mold.copy(), false).isEmpty(), "Mold is not consumed as a process input");
        h.assertTrue(!input.insertItem(0, new ItemStack(ModItems.WET_BILL.get()), false).isEmpty(), "Wrong stage remains unconsumed");
        // IE persists the installed item through its normal common state serialization.
        var tag = new CompoundTag();
        stateType.getMethod("writeSyncNBT", CompoundTag.class, net.minecraft.core.HolderLookup.Provider.class)
                .invoke(state, tag, h.getLevel().registryAccess());
        var reloaded = stateType.getConstructor(initialType).newInstance(initial);
        stateType.getMethod("readSyncNBT", CompoundTag.class, net.minecraft.core.HolderLookup.Provider.class)
                .invoke(reloaded, tag, h.getLevel().registryAccess());
        h.assertTrue(((ItemStack) installedField.get(reloaded)).is(mold.getItem()), "IE mold state reload");
        player.setShiftKeyDown(true);
        click.invoke(logic, context, BlockPos.ZERO, player, InteractionHand.MAIN_HAND, hit, false);
        h.assertTrue(player.getMainHandItem().is(mold.getItem()) && ((ItemStack) installedField.get(state)).isEmpty(), "Native shift click returns reusable mold");
        h.succeed();
    }

    private static Object proxy(Class<?> type, InvocationHandler handler) {
        return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler);
    }
}
