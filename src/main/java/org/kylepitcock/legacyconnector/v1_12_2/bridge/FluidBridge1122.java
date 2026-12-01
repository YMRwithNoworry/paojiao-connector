package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.BlockFluidClassic;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.kylepitcock.legacyconnector.core.Ids;
import org.kylepitcock.legacyconnector.core.registry.LegacyRegistrar;
import org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forge 1.12.2 fluids -> NeoForge fluids, so tiles and items that answer {@code FLUID_HANDLER_CAPABILITY} work with modern pipes,
 * tanks and Create. SRP's dead blood also exposes its legacy block's flow levels to the modern world.
 */
public final class FluidBridge1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Fluids1122");
    private static final Map<String, Fluid> MODERN = new HashMap<>();
    private static final Map<Fluid, String> NAMES = new HashMap<>();
    private static volatile DeadBloodFluid deadBlood;

    private FluidBridge1122() {}

    /** Registers a modern fluid for every 1.12.2 fluid (call while registries are open, after the mods registered theirs). */
    public static synchronized void register() {
        for (var e : FluidRegistry.getRegisteredFluids().entrySet()) {
            String name = e.getKey();
            if (MODERN.containsKey(name)) continue;
            Fluid modern;
            if (name.equals("water")) modern = net.minecraft.world.level.material.Fluids.WATER;
            else if (name.equals("lava")) modern = net.minecraft.world.level.material.Fluids.LAVA;
            else {
                try {
                    var legacy = e.getValue();
                    String namespace = "legacyconnector";
                    var block = legacy.getBlock();
                    if (block != null && block.getRegistryName() != null) namespace = block.getRegistryName().getNamespace();
                    boolean inWorld = name.equals("deadblood") && block instanceof BlockFluidClassic && isDeadBlood(block);
                    ResourceLocation id = ResourceLocation.fromNamespaceAndPath(namespace, Ids.normalizePath(name).replace('/', '_'));
                    if (BuiltInRegistries.FLUID.containsKey(id)) id = ResourceLocation.fromNamespaceAndPath("legacyconnector", "f1122_" + id.getNamespace() + "_" + id.getPath());
                    FluidType type = new FluidType(FluidType.Properties.create().descriptionId(legacy.getUnlocalizedName())
                            .density(legacy.getDensity()).temperature(legacy.getTemperature()).viscosity(legacy.getViscosity())
                            .lightLevel(legacy.getLuminosity()).canSwim(inWorld).canDrown(false).supportsBoating(false));
                    LegacyRegistrar.register(net.neoforged.neoforge.registries.NeoForgeRegistries.FLUID_TYPES, id, type);
                    modern = inWorld ? new DeadBloodFluid(type, (BlockFluidClassic) block) : new SourceFluid(type);
                    LegacyRegistrar.register(BuiltInRegistries.FLUID, id, modern);
                    if (modern instanceof DeadBloodFluid blood) deadBlood = blood;
                } catch (RuntimeException | LinkageError ex) {
                    LOG.warn("Could not register the modern fluid of {}", name, ex);
                    continue;
                }
            }
            MODERN.put(name, modern);
            NAMES.put(modern, name);
        }
        org.kylepitcock.legacyconnector.v1_12_2.bridge.BlockBridge1122.refreshDeadBloodStateCache();
        LOG.info("Registered {} 1.12.2 fluid(s) as modern fluids", MODERN.size());
    }

    public static boolean isDeadBlood(legacyconnector.v1_12_2.net.minecraft.block.Block block) {
        return block instanceof BlockFluidClassic && block.getRegistryName() != null
                && block.getRegistryName().toString().equals("srparasites:deadblood");
    }

    public static FluidState deadBloodState(int meta) {
        DeadBloodFluid fluid = deadBlood;
        return fluid == null ? Fluids.EMPTY.defaultFluidState() : fluid.defaultFluidState().setValue(DeadBloodFluid.LEVEL, meta);
    }

    public static void registerDeadBloodClient(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
        DeadBloodFluid fluid = deadBlood;
        if (fluid == null) return;
        var legacy = fluid.block.getFluid();
        event.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return org.kylepitcock.legacyconnector.v1_12_2.client.Sprites1122.modernName(legacy.getStill().toString());
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return org.kylepitcock.legacyconnector.v1_12_2.client.Sprites1122.modernName(legacy.getFlowing().toString());
            }
        }, fluid.getFluidType());
    }

    public static void setDeadBloodRenderLayer() {
        DeadBloodFluid fluid = deadBlood;
        if (fluid != null) {
            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(fluid, net.minecraft.client.renderer.RenderType.translucent());
        }
    }

    public static synchronized FluidStack toModern(legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack stack) {
        if (stack == null || stack.amount <= 0 || stack.getFluid() == null) return FluidStack.EMPTY;
        Fluid fluid = MODERN.get(stack.getFluid().getName());
        return fluid == null ? FluidStack.EMPTY : new FluidStack(fluid, stack.amount);
    }

    public static synchronized legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack fromModern(FluidStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        String name = NAMES.get(stack.getFluid());
        var legacy = name == null ? null : FluidRegistry.getFluid(name);
        return legacy == null ? null : new legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack(legacy, stack.getAmount());
    }

    /** A tile's Forge fluid handler capability seen from {@code side} as NeoForge's, or null. */
    public static IFluidHandler forTile(Object tile, Direction side) {
        if (!(tile instanceof legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity t)) return null;
        EnumFacing facing = side == null ? null : EnumFacing.mcc$of(side);
        var handler = t.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, facing);
        return handler == null ? null : new Handler(handler);
    }

    /** The fluid handler of an item stack, looked up on every call so it reads and writes the stack's live data. */
    public static net.neoforged.neoforge.fluids.capability.IFluidHandlerItem forStack(net.minecraft.world.item.ItemStack stack) {
        return new StackHandler(stack);
    }

    private static class Handler implements IFluidHandler {
        final legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.IFluidHandler handler;

        Handler(legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.IFluidHandler handler) {
            this.handler = handler;
        }

        legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.IFluidHandler target() {
            return handler;
        }

        @Override
        public int getTanks() {
            IFluidTankProperties[] p = target().getTankProperties();
            return p == null ? 0 : p.length;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            IFluidTankProperties[] p = target().getTankProperties();
            return p == null || tank >= p.length ? FluidStack.EMPTY : toModern(p[tank].getContents());
        }

        @Override
        public int getTankCapacity(int tank) {
            IFluidTankProperties[] p = target().getTankProperties();
            return p == null || tank >= p.length ? 0 : p[tank].getCapacity();
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            IFluidTankProperties[] p = target().getTankProperties();
            var legacy = fromModern(stack);
            return legacy != null && p != null && tank < p.length && p[tank].canFillFluidType(legacy);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            var legacy = fromModern(resource);
            return legacy == null ? 0 : target().fill(legacy, action.execute());
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            var legacy = fromModern(resource);
            return legacy == null ? FluidStack.EMPTY : toModern(target().drain(legacy, action.execute()));
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return toModern(target().drain(maxDrain, action.execute()));
        }
    }

    /** An item's handler: the legacy provider is asked again on each call (it keeps its state in the stack's NBT). */
    private static final class StackHandler extends Handler implements net.neoforged.neoforge.fluids.capability.IFluidHandlerItem {
        private final net.minecraft.world.item.ItemStack stack;

        StackHandler(net.minecraft.world.item.ItemStack stack) {
            super(null);
            this.stack = stack;
        }

        @Override
        legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.IFluidHandler target() {
            var view = Stacks1122.fromModern(stack);
            var h = view.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
            return h == null ? EMPTY : h;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            int r = super.fill(resource, action);
            if (action.execute()) Stacks1122.flushViews();
            return r;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack r = super.drain(resource, action);
            if (action.execute()) Stacks1122.flushViews();
            return r;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack r = super.drain(maxDrain, action);
            if (action.execute()) Stacks1122.flushViews();
            return r;
        }

        @Override
        public net.minecraft.world.item.ItemStack getContainer() {
            return stack;
        }
    }

    private static final legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.IFluidHandler EMPTY =
            legacyconnector.v1_12_2.net.minecraftforge.fluids.capability.templates.EmptyFluidHandler.INSTANCE;

    /** A source-only fluid that exists for stacks and tanks; the world holds the legacy fluid block instead. */
    private static class SourceFluid extends Fluid {
        private final FluidType type;

        SourceFluid(FluidType type) {
            this.type = type;
        }

        @Override
        public FluidType getFluidType() {
            return type;
        }

        @Override
        public net.minecraft.world.item.Item getBucket() {
            return Items.AIR;
        }

        @Override
        protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid, Direction direction) {
            return true;
        }

        @Override
        protected Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState state) {
            return Vec3.ZERO;
        }

        @Override
        public int getTickDelay(net.minecraft.world.level.LevelReader level) {
            return 0;
        }

        @Override
        protected float getExplosionResistance() {
            return 0;
        }

        @Override
        public float getHeight(FluidState state, BlockGetter level, BlockPos pos) {
            return 1;
        }

        @Override
        public float getOwnHeight(FluidState state) {
            return 1;
        }

        @Override
        protected BlockState createLegacyBlock(FluidState state) {
            return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }

        @Override
        public int getAmount(FluidState state) {
            return 8;
        }

        @Override
        public VoxelShape getShape(FluidState state, BlockGetter level, BlockPos pos) {
            return Shapes.empty();
        }
    }

    /** Fluid states describe the surface and current; BlockFluidClassic still runs all spread and decay ticks. */
    private static final class DeadBloodFluid extends SourceFluid {
        private static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 15);
        private final BlockFluidClassic block;

        DeadBloodFluid(FluidType type, BlockFluidClassic block) {
            super(type);
            this.block = block;
        }

        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            builder.add(LEVEL);
        }

        @Override
        protected Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState state) {
            return block.getFlowVector(WorldBridge1122.access(level), legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.mcc$of(pos)).mcc$modern();
        }

        @Override
        public float getHeight(FluidState state, BlockGetter level, BlockPos pos) {
            return level.getFluidState(pos.above()).getType() == this ? 1.0F : getOwnHeight(state);
        }

        @Override
        public float getOwnHeight(FluidState state) {
            int quanta = block.getQuantaPerBlock();
            return getAmount(state) / (float) quanta * ((quanta - 1) / (float) quanta);
        }

        @Override
        protected BlockState createLegacyBlock(FluidState state) {
            if (!(block.mcc$modern instanceof net.minecraft.world.level.block.Block modernBlock)) {
                return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            }
            return modernBlock.defaultBlockState().setValue(Legacy1122Block.META, state.getValue(LEVEL));
        }

        @Override
        public boolean isSource(FluidState state) {
            return state.getValue(LEVEL) == 0;
        }

        @Override
        public int getAmount(FluidState state) {
            return Math.max(0, block.getQuantaPerBlock() - state.getValue(LEVEL));
        }

        @Override
        public VoxelShape getShape(FluidState state, BlockGetter level, BlockPos pos) {
            return Shapes.box(0, 0, 0, 1, getHeight(state, level, pos), 1);
        }
    }
}
