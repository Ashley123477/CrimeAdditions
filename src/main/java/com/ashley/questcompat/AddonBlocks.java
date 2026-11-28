package com.ashley.questcompat;
import com.mojang.serialization.MapCodec;
import dev.ftb.mods.ftbquests.quest.loot.LootCrate;
import dev.ftb.mods.ftbquests.registry.ModDataComponents;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class AddonBlocks {
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("questsadditions");
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("questsadditions");
    private static final DeferredRegister.Items OWN_ITEMS=DeferredRegister.createItems("crimequestaddons");
    public static final DeferredItem<Item> LEGACY_FILTER=OWN_ITEMS.register("legacy_filter",()->new Item(new Item.Properties().stacksTo(1)));
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"questsadditions");
    public static final DeferredBlock<CrateBlock> CRATE=BLOCKS.register("lootcrate_block",()->new CrateBlock(BlockBehaviour.Properties.of().strength(2).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredItem<CrateItem> CRATE_ITEM=ITEMS.register("lootcrate_block",()->new CrateItem(CRATE.get(),new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<CrateEntity>> ENTITY=ENTITIES.register("lootcrate_block",()->BlockEntityType.Builder.of(CrateEntity::new,CRATE.get()).build(null));
    public static void register(IEventBus bus){BLOCKS.register(bus);ITEMS.register(bus);OWN_ITEMS.register(bus);ENTITIES.register(bus);bus.addListener(AddonBlocks::creative);}
    private static void creative(net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e){if(e.getTabKey()==CreativeModeTabs.FUNCTIONAL_BLOCKS){e.accept(CRATE_ITEM);for(var crate:LootCrate.getLootCrates(true).values()){var stack=new ItemStack(CRATE_ITEM.get());stack.set(ModDataComponents.LOOT_CRATE.get(),crate.getStringID());e.accept(stack);}}}
    public static final class CrateItem extends BlockItem {
        public CrateItem(Block b,Properties p){super(b,p);}
        public boolean isFoil(ItemStack s){var crate=LootCrate.getLootCrates(true).get(s.getOrDefault(ModDataComponents.LOOT_CRATE.get(),""));return crate!=null && crate.isGlow();}
        public Component getName(ItemStack s){var crate=LootCrate.getLootCrates(true).get(s.getOrDefault(ModDataComponents.LOOT_CRATE.get(),""));return crate==null?Component.literal("Quest Loot Crate"):crate.getTable().getTitle();}
        public void appendHoverText(ItemStack s,TooltipContext ctx,java.util.List<Component> lines,TooltipFlag flag){super.appendHoverText(s,ctx,lines,flag);String type=s.getOrDefault(ModDataComponents.LOOT_CRATE.get(),"");if(!type.isBlank())lines.add(Component.literal("Crate: "+type));}
    }
    public static final class CrateBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
        public static final MapCodec<CrateBlock> CODEC=simpleCodec(CrateBlock::new);
        public CrateBlock(BlockBehaviour.Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH).setValue(BlockStateProperties.WATERLOGGED,false));}
        protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
        protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.HORIZONTAL_FACING,BlockStateProperties.WATERLOGGED);}
        public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite()).setValue(BlockStateProperties.WATERLOGGED,c.getLevel().getFluidState(c.getClickedPos()).getType()==Fluids.WATER);}
        protected BlockState rotate(BlockState s,Rotation r){return s.setValue(BlockStateProperties.HORIZONTAL_FACING,r.rotate(s.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
        protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
        protected FluidState getFluidState(BlockState s){return s.getValue(BlockStateProperties.WATERLOGGED)?Fluids.WATER.getSource(false):super.getFluidState(s);}
        protected BlockState updateShape(BlockState s,Direction d,BlockState other,LevelAccessor l,BlockPos p,BlockPos q){if(s.getValue(BlockStateProperties.WATERLOGGED))l.scheduleTick(p,Fluids.WATER,Fluids.WATER.getTickDelay(l));return super.updateShape(s,d,other,l,p,q);}
        protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Block.box(1,0,1,15,14,15);}
        protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
        public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new CrateEntity(p,s);}
        public ItemStack getCloneItemStack(LevelReader level,BlockPos pos,BlockState state){var stack=new ItemStack(CRATE_ITEM.get());if(level.getBlockEntity(pos) instanceof CrateEntity be)stack.set(ModDataComponents.LOOT_CRATE.get(),be.type);return stack;}
        protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){
            if(!(l.getBlockEntity(p) instanceof CrateEntity be))return InteractionResult.PASS;
            var crate=LootCrate.getLootCrates(l.isClientSide()).get(be.type);if(crate==null)return InteractionResult.PASS;
            if(player instanceof net.minecraft.server.level.ServerPlayer sp){
                var table=crate.getTable();for(var r:table.getWeightedRewards())if(r.getWeight()==0)r.getReward().claim(sp,true);
                for(var r:table.generateWeightedRandomRewards(sp.getRandom(),1,true))if(r.getWeight()>0)r.getReward().claim(sp,true);
                l.setBlock(p,s.getValue(BlockStateProperties.WATERLOGGED)?Blocks.WATER.defaultBlockState():Blocks.AIR.defaultBlockState(),3);
            }return InteractionResult.sidedSuccess(l.isClientSide());
        }
    }
    public static final class CrateEntity extends BlockEntity {
        public String type="";
        public CrateEntity(BlockPos p,BlockState s){super(ENTITY.get(),p,s);}
        protected void loadAdditional(CompoundTag n,HolderLookup.Provider p){super.loadAdditional(n,p);type=n.getString("type");}
        protected void saveAdditional(CompoundTag n,HolderLookup.Provider p){super.saveAdditional(n,p);n.putString("type",type);}
        protected void applyImplicitComponents(DataComponentInput i){super.applyImplicitComponents(i);type=i.getOrDefault(ModDataComponents.LOOT_CRATE.get(),type);}
        protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder b){super.collectImplicitComponents(b);b.set(ModDataComponents.LOOT_CRATE.get(),type);}
        public CompoundTag getUpdateTag(HolderLookup.Provider p){return saveWithoutMetadata(p);}
        public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    }
}
