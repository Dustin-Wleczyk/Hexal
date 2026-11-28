package org.hexcasting.addons.acceptance;

import at.petrak.hexcasting.api.HexAPI;
import at.petrak.hexcasting.api.HexRegistries;
import at.petrak.hexcasting.api.casting.ActionRegistryEntry;
import at.petrak.hexcasting.api.casting.arithmetic.Arithmetic;
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv;
import at.petrak.hexcasting.api.casting.eval.ResolvedPatternType;
import at.petrak.hexcasting.api.casting.math.HexDir;
import at.petrak.hexcasting.api.casting.eval.sideeffects.OperatorSideEffect;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.iota.*;
import at.petrak.hexcasting.api.casting.math.HexPattern;
import at.petrak.hexcasting.api.utils.TreeList;
import at.petrak.hexcasting.common.lib.HexItems;
import at.petrak.hexcasting.common.lib.hex.HexActions;
import at.petrak.hexcasting.common.items.magic.ItemMediaHolder;
import at.petrak.hexcasting.api.misc.MediaConstants;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.LoggerFactory;
import ram.talia.hexal.HexalNative;
import ram.talia.hexal.api.HexalAPI;
import ram.talia.hexal.api.casting.iota.MoteIota;
import ram.talia.hexal.api.casting.iota.GateIota;
import ram.talia.hexal.api.mediafieditems.MediafiedItemManager;
import ram.talia.hexal.common.blocks.entity.BlockEntityMediafiedStorage;
import ram.talia.hexal.common.blocks.entity.BlockEntityRelay;
import ram.talia.hexal.common.entities.TickingWisp;
import ram.talia.hexal.common.entities.WanderingWisp;
import ram.talia.hexal.common.blocks.entity.BlockEntitySlipway;
import ram.talia.hexal.common.entities.ProjectileWisp;
import ram.talia.moreiotas.api.casting.iota.ItemStackIota;
import ram.talia.moreiotas.api.casting.iota.StringIota;
import ram.talia.moreiotas.api.casting.iota.ItemTypeIota;
import ram.talia.moreiotas.common.casting.arithmetic.ItemArithmetic;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod("hexal_acceptance")
public final class HexalMoteAcceptance {
    private static final BlockPos STORE = new BlockPos(5, 81, 5);
    private static final BlockPos DENIED = STORE.east(3);
    private static final BlockPos CHEST = STORE.south();
    private static final BlockPos RELAY_WEST = STORE.south(4);
    private static final BlockPos RELAY_EAST = RELAY_WEST.east(4);
    private static final Vec3 DROP = Vec3.atCenterOf(CHEST.east(2));
    private static final UUID PLAYER = UUID.fromString("c5d7fb20-b032-466f-9b38-3ed399f38837");
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("HexalMoteAcceptance");

    public HexalMoteAcceptance() {
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (event.getPos().equals(DENIED)) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> {
            var level = event.getServer().overworld();
            level.setChunkForced(0, 0, true);
            level.getChunk(0, 0);
            var directory = FMLPaths.GAMEDIR.get();
            if (!Files.exists(directory.resolve("captured")) && !Files.exists(directory.resolve("gate-captured.txt"))
                    && !Files.exists(directory.resolve("wisp-captured.txt"))) {
                var block = HexalNative.Companion.getSTORAGE().get().defaultBlockState();
                level.setBlockAndUpdate(STORE, block);
                level.setBlockAndUpdate(DENIED, block);
                level.setBlockAndUpdate(CHEST, Blocks.CHEST.defaultBlockState());
                var relay = HexalNative.Companion.getRELAY().get().defaultBlockState();
                level.setBlockAndUpdate(RELAY_WEST, relay);
                level.setBlockAndUpdate(RELAY_EAST, relay);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            int tick = event.getServer().getTickCount();
            if (FMLPaths.GAMEDIR.get().getFileName().toString().startsWith("acceptance-server-hexal-wisps-")) {
                if (tick == 10 || tick == 17) runWisp(event, tick);
            } else if (FMLPaths.GAMEDIR.get().getFileName().toString().startsWith("acceptance-server-hexal-slipway-")) {
                if (tick == 10 || tick == 16) runSlipway(event, tick);
            } else if (tick == 10) {
                run(event);
            }
        });
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @SuppressWarnings("unchecked")
    private static HexPattern pattern(String path) {
        var actions = (Registry<ActionRegistryEntry>) BuiltInRegistries.REGISTRY.getValue(HexRegistries.ACTION.identifier());
        return actions.getValue(HexalAPI.modLoc(path)).prototype();
    }

    private static TreeList<Iota> cast(ServerPlayer player, HexPattern pattern, boolean success, Iota... inputs) {
        var image = new CastingImage(TreeList.from(List.of(inputs)), 0, TreeList.empty(), false, false, 0, Map.of());
        var mishapText = new StringBuilder();
        var vm = new CastingVM(image, new StaffCastEnv(player, InteractionHand.MAIN_HAND) {
            @Override
            protected void sendMishapMsgToPlayer(OperatorSideEffect.DoMishap mishap) {
                mishapText.append(mishap.getMishap().errorMessageWithName(this, mishap.getErrorCtx()).getString());
                super.sendMishapMsgToPlayer(mishap);
            }
        });
        var result = vm.queueExecuteAndWrapIotas(List.of(new PatternIota(pattern)), player.level());
        check(result.getResolutionType().getSuccess() == success, "Expected " + success + ", got " + result.getResolutionType() + " for " + pattern + " " + List.of(inputs) + " " + mishapText);
        return vm.getImage().getStack();
    }

    private static TreeList<Iota> cast(ServerPlayer player, String id, Iota... inputs) {
        return cast(player, pattern(id), true, inputs);
    }

    private static Vec3Iota position(BlockPos pos) {
        return new Vec3Iota(Vec3.atCenterOf(pos));
    }

    private static void verifyStack(Iota value, int count) {
        check(value instanceof ItemStackIota, "actual MoreIotas ItemStackIota");
        var stack = ((ItemStackIota) value).getItemStack();
        check(stack.is(Items.DIAMOND) && stack.getCount() == count
                && stack.getHoverName().getString().equals("Hexal keeps components"), "exact native item and components");
    }

    private static void capture(ServerPlayer player, ServerLevel world, Path directory) throws Exception {
        var store = (BlockEntityMediafiedStorage) world.getBlockEntity(STORE);
        check(MediafiedItemManager.isStorageLoaded(store.getUuid()), "registered real ticking storage");
        var item = new ItemStack(Items.DIAMOND, 17);
        item.set(DataComponents.CUSTOM_NAME, Component.literal("Hexal keeps components"));
        var pos = Vec3.atCenterOf(STORE.east());
        var dropped = new ItemEntity(world, pos.x, pos.y, pos.z, item);
        check(world.addFreshEntity(dropped), "world item input");
        cast(player, pattern("mote/make"), false, new EntityIota(dropped));
        check(!dropped.isRemoved() && store.getStoredItems().isEmpty(), "unbound make leaves item in the world");
        cast(player, "mote/storage/bind", position(STORE));
        check(store.getUuid().equals(MediafiedItemManager.getBoundStorage(player)), "registered spell binds store");
        var mote = (MoteIota) cast(player, "mote/make", new EntityIota(dropped)).getLast();
        check(dropped.isRemoved() && mote.getCount() == 17, "mote absorbs world item");
        check(cast(player, Arithmetic.ABS, true, mote).getLast().equals(new DoubleIota(17)), "mote count registered arithmetic");
        verifyStack(cast(player, ItemArithmetic.EXTRACT_ITEM, true, mote).getLast(), 17);
        var types = (ListIota) cast(player, "mote/contained_type/get").getLast();
        check(types.getList().size() == 1 && ((ItemTypeIota) types.getList().getFirst()).getItem() == Items.DIAMOND,
                "actual MoreIotas type from native contents");
        var listed = (ListIota) cast(player, "mote/contained/get", new ItemTypeIota(Items.DIAMOND)).getLast();
        check(listed.getList().equals(List.of(mote)), "find mote by real B1 type");
        cast(player, "mote/storage/bind", position(DENIED));
        check(store.getUuid().equals(MediafiedItemManager.getBoundStorage(player)), "canceled interaction preserves binding");
        check(cast(player, "mote/storage/set", mote, position(DENIED)).getLast().equals(mote)
                && mote.getCount() == 17, "canceled storage transfer preserves reference and count");

        var pieces = cast(player, "mote/split", mote, new DoubleIota(5));
        var split = (MoteIota) pieces.getLast();
        check(pieces.getFirst().equals(mote) && mote.getCount() == 12 && split.getCount() == 5, "split conservation");
        cast(player, "mote/return", split, new Vec3Iota(DROP), new DoubleIota(2));
        int returned = world.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(DROP, 1.0, 1.0, 1.0)).stream()
                .filter(entity -> entity.getItem().getHoverName().getString().equals("Hexal keeps components"))
                .mapToInt(entity -> entity.getItem().getCount()).sum();
        check(returned == 2 && mote.getCount() + split.getCount() + returned == 17, "actual world return conserves items");

        var log = new ItemStack(Items.OAK_LOG, 3);
        var preview = (ListIota) cast(player, "mote/craft/preview", ItemStackIota.createFiltered(log)).getLast();
        var plankPreview = ((ItemStackIota) preview.getList().getFirst()).getItemStack();
        check(plankPreview.is(Items.OAK_PLANKS) && plankPreview.getCount() == 4, "registered vanilla recipe preview");
        var logEntity = new ItemEntity(world, pos.x, pos.y, pos.z, log);
        check(world.addFreshEntity(logEntity), "world crafting inputs");
        var logMote = (MoteIota) cast(player, "mote/make", new EntityIota(logEntity)).getLast();
        cast(player, pattern("mote/craft"), false, new ListIota(List.of(logMote, logMote)));
        check(logMote.getCount() == 3, "duplicate recipe reference leaves input intact");
        var products = (ListIota) cast(player, "mote/craft", logMote).getLast();
        var planks = (MoteIota) products.getList().getFirst();
        check(planks.getItem() == Items.OAK_PLANKS && planks.getCount() == 12 && logMote.selfOrNull() == null,
                "real batch crafting consumes inputs and allocates outputs");
        var place = STORE.south(3);
        world.setBlockAndUpdate(place, Blocks.STONE.defaultBlockState());
        cast(player, "mote/use_on", planks, position(place), new Vec3Iota(new Vec3(0, 1, 0)));
        check(world.getBlockState(place.above()).is(Blocks.OAK_PLANKS) && planks.getCount() == 11
                && player.getMainHandItem().is(HexItems.STAFF_OAK.get()), "native block use consumes one and restores staff");
        cast(player, "mote/return", planks, new Vec3Iota(DROP));
        check(planks.selfOrNull() == null, "crafted outputs returned to world");

        var villager = net.minecraft.world.entity.EntityTypes.VILLAGER.create(world, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        villager.setPos(Vec3.atCenterOf(STORE.west(2)));
        check(world.addFreshEntity(villager), "trade villager spawned");
        var offer = new net.minecraft.world.item.trading.MerchantOffer(new net.minecraft.world.item.trading.ItemCost(Items.EMERALD, 2),
                new ItemStack(Items.BREAD, 3), 2, 1, 0);
        villager.getOffers().clear();
        villager.getOffers().add(offer);
        var offers = (ListIota) cast(player, "mote/trade/get", new EntityIota(villager)).getLast();
        check(offers.getList().size() == 1 && villager.getTradingPlayer() == null, "trade query exposes offers without leaving UI ownership");
        var emeralds = new ItemEntity(world, pos.x, pos.y, pos.z, new ItemStack(Items.EMERALD, 6));
        check(world.addFreshEntity(emeralds), "trade payment world input");
        var payment = (MoteIota) cast(player, "mote/make", new EntityIota(emeralds)).getLast();
        var bread = (MoteIota) cast(player, "mote/trade", new EntityIota(villager), payment).getLast();
        check(offer.isOutOfStock() && payment.getCount() == 2 && bread.getItem() == Items.BREAD
                && bread.getCount() == 6 && villager.getTradingPlayer() == null, "real stock-limited trade");
        cast(player, "mote/return", payment, new Vec3Iota(DROP));
        cast(player, "mote/return", bread, new Vec3Iota(DROP));

        var composition = new ListIota(List.of(mote, split));
        var focus = new ItemStack(HexItems.FOCUS.get());
        check(HexAPI.instance().findIotaHolder(focus).writeIota(composition, false), "mote references stored in actual focus");
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), world.registryAccess());
        try {
            ItemStack.STREAM_CODEC.encode(buffer, focus);
            var decoded = HexAPI.instance().findIotaHolder(ItemStack.STREAM_CODEC.decode(buffer)).readIota();
            check(composition.equals(decoded) && buffer.readableBytes() == 0, "typed focus wire references");
        } finally {
            buffer.release();
        }
        ((ChestBlockEntity) world.getBlockEntity(CHEST)).setItem(0, focus);
        Files.writeString(directory.resolve("captured"), store.getUuid().toString());
        LOG.info("HEXAL MOTE CAPTURE PASS");
    }

    private static void restart(ServerPlayer player, ServerLevel world, Path directory) throws Exception {
        var store = (BlockEntityMediafiedStorage) world.getBlockEntity(STORE);
        check(store.getUuid().toString().equals(Files.readString(directory.resolve("captured"))), "native store UUID survives restart");
        var focus = ((ChestBlockEntity) world.getBlockEntity(CHEST)).getItem(0);
        var data = ((ListIota) HexAPI.instance().findIotaHolder(focus).readIota()).getList();
        var mote = (MoteIota) data.getFirst();
        var split = (MoteIota) data.getLast();
        verifyStack(cast(player, ItemArithmetic.EXTRACT_ITEM, true, mote).getLast(), 12);
        verifyStack(cast(player, ItemArithmetic.EXTRACT_ITEM, true, split).getLast(), 3);
        var merged = (MoteIota) cast(player, Arithmetic.ADD, true, mote, split).getLast();
        check(merged.getCount() == 15 && split.selfOrNull() == null && store.getStoredItems().size() == 1,
                "mote merge conserves quantity and invalidates old reference");
        LOG.info("HEXAL MOTE RESTART PASS");
    }

    private static ServerPlayer linkPlayer(ServerLevel world, String name, Path file) throws Exception {
        var id = UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        var player = new ServerPlayer(world.getServer(), world, new GameProfile(id, name), ClientInformation.createDefault());
        player.connection = FakePlayerFactory.getMinecraft(world).connection;
        player.connection.markClientLoaded();
        if (Files.exists(file)) {
            player.load(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(),
                    NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap())));
        }
        player.setPos(6, 81, 5);
        world.addNewPlayer(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HexItems.STAFF_OAK.get()));
        player.getInventory().add(new ItemStack(HexItems.CHARGED_AMETHYST.get(), 64));
        return player;
    }

    private static void saveLinkPlayer(ServerPlayer player, Path file) throws Exception {
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, player.registryAccess());
        player.saveWithoutId(output);
        NbtIo.writeCompressed(output.buildResult(), file);
    }

    private static void checkLinkCount(ServerPlayer player, String id, int count) {
        check(cast(player, id).getLast().equals(new DoubleIota(count)), id + " must equal " + count);
    }

    private static void checkLinks(ServerLevel world, Path directory, boolean restoring) throws Exception {
        var senderFile = directory.resolve("link-sender.dat");
        var recipientFile = directory.resolve("link-recipient.dat");
        var sender = linkPlayer(world, "HexalSender", senderFile);
        var recipient = linkPlayer(world, "HexalRecipient", recipientFile);
        recipient.setPos(8, 81, 5);
        var zero = new DoubleIota(0);
        if (!restoring) {
            cast(sender, pattern("link"), false, new EntityIota(sender));
            cast(sender, "link", new EntityIota(recipient));
            cast(sender, "link", new EntityIota(recipient));
            checkLinkCount(sender, "link/num", 1);
            checkLinkCount(recipient, "link/num", 1);
            check(cast(sender, "link/get_index", new EntityIota(recipient)).getLast().equals(zero), "bidirectional indexed link");
            for (int i = 0; i < 65; i++) {
                // Each cast can consume a whole item when the source cannot return fractional media.
                if (i == 32) sender.getInventory().add(new ItemStack(HexItems.CHARGED_AMETHYST.get(), 64));
                cast(sender, "link/comm/send", zero, StringIota.makeUnchecked("mail-" + i));
            }
            checkLinkCount(recipient, "link/comm/num", 64);
            check(cast(recipient, "link/comm/read").getLast() instanceof StringIota value
                    && value.getString().equals("mail-0"), "typed FIFO read");
            checkLinkCount(recipient, "link/comm/num", 63);
            var openImage = new CastingImage(TreeList.from(List.of(zero)), 0, TreeList.empty(), false, false, 0, Map.of());
            var vm = new CastingVM(openImage, new StaffCastEnv(sender, InteractionHand.MAIN_HAND));
            var opened = vm.queueExecuteAndWrapIota(new PatternIota(pattern("link/comm/open_transmit")), world);
            check(opened.getResolutionType().getSuccess() && !opened.isStackClear()
                    && opened.getStackDescs().getFirst() instanceof EntityIota target && target.getEntity(world) == recipient,
                    "open shows the real recipient in the staff response");
            saveLinkPlayer(sender, senderFile);
            saveLinkPlayer(recipient, recipientFile);
            LOG.info("HEXAL PLAYER LINK CAPTURE PASS");
        } else {
            checkLinkCount(sender, "link/num", 1);
            checkLinkCount(recipient, "link/num", 1);
            var linked = cast(recipient, "link/get", zero).getLast();
            check(linked instanceof EntityIota entity && entity.getEntity(world) == sender,
                    "saved UUID resolves to the new player entity");
            checkLinkCount(recipient, "link/comm/num", 63);
            for (int i = 1; i < 64; i++) {
                check(cast(recipient, "link/comm/read").getLast() instanceof StringIota value
                        && value.getString().equals("mail-" + i), "restored typed FIFO message " + i);
            }
            check(cast(recipient, "link/comm/read").getLast() instanceof NullIota, "empty read");
            checkTransmission(sender, recipient, world);
            cast(sender, "link/comm/send", zero, StringIota.makeUnchecked("clear me"));
            cast(recipient, "link/comm/clear");
            checkLinkCount(recipient, "link/comm/num", 0);
            cast(sender, "link/unlink", zero);
            checkLinkCount(sender, "link/num", 0);
            checkLinkCount(recipient, "link/num", 0);
            cast(sender, pattern("link/comm/send"), false, zero, new DoubleIota(1));
            cast(sender, "link/others", new EntityIota(sender), new EntityIota(recipient));
            cast(sender, "link/unlink/others", new EntityIota(sender), new EntityIota(recipient));
            checkLinkCount(sender, "link/num", 0);
            checkLinkCount(recipient, "link/num", 0);
            cast(sender, "link", new EntityIota(recipient));
            recipient.setPos(160, 81, 5);
            NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(sender));
            checkLinkCount(sender, "link/num", 0);
            checkLinkCount(recipient, "link/num", 0);
            LOG.info("HEXAL PLAYER LINK RESTART PASS");
        }
    }

    private static void checkTransmission(ServerPlayer sender, ServerPlayer recipient, ServerLevel world) {
        var vm = new CastingVM(new CastingImage(), new StaffCastEnv(sender, InteractionHand.MAIN_HAND));
        var forwarded = vm.queueExecuteAndWrapIota(StringIota.makeUnchecked("transmitted after restart"), world);
        check(forwarded.getResolutionType() == ResolvedPatternType.ESCAPED && vm.getImage().getStack().isEmpty(),
                "saved transmit target forwards the iota instead of modifying local stack");
        check(cast(recipient, "link/comm/read").getLast() instanceof StringIota value
                && value.getString().equals("transmitted after restart"), "received the actual forwarded string");

        var escape = new PatternIota(HexPattern.fromAngleString("qqqaw", HexDir.WEST));
        var close = new PatternIota(pattern("link/comm/close_transmit"));
        vm.queueExecuteAndWrapIota(escape, world);
        check(vm.getImage().getEscapeNext(), "unescaped escape is executed locally");
        vm.queueExecuteAndWrapIota(close, world);
        check(!vm.getImage().getEscapeNext() && cast(recipient, "link/comm/read").getLast().equals(close),
                "escaped stop pattern is forwarded and escape flag is consumed");
        var closed = vm.queueExecuteAndWrapIota(close, world);
        check(closed.getResolutionType().getSuccess() && closed.isStackClear(), "unescaped stop closes the channel");
        var local = vm.queueExecuteAndWrapIota(new PatternIota(pattern("link/num")), world);
        check(local.getResolutionType().getSuccess() && vm.getImage().getStack().size() == 1
                && vm.getImage().getStack().getLast().equals(new DoubleIota(1)), "closed channel resumes local casting");
        checkLinkCount(recipient, "link/comm/num", 0);
        LOG.info("HEXAL STAFF TRANSMISSION RESTART PASS");
    }

    private static void checkRelay(ServerLevel world, Path directory, boolean restoring) throws Exception {
        var aFile = directory.resolve("relay-sender.dat");
        var bFile = directory.resolve("relay-recipient.dat");
        var sender = linkPlayer(world, "RelaySender", aFile);
        var recipient = linkPlayer(world, "RelayRecipient", bFile);
        var west = (BlockEntityRelay) world.getBlockEntity(RELAY_WEST);
        var east = (BlockEntityRelay) world.getBlockEntity(RELAY_EAST);
        check(west != null && east != null, "registered relay block entities");
        var zero = new DoubleIota(0);
        var red = HexItems.DYE_PIGMENTS.get(DyeColor.RED).get();
        if (!restoring) {
            check(world.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, HexalAPI.modLoc("relay"))).isPresent(),
                    "original shaped relay recipe loads");
            cast(sender, "link", position(RELAY_WEST));
            cast(recipient, "link", position(RELAY_EAST));
            cast(recipient, "link", position(RELAY_WEST));
            cast(sender, "link/others", position(RELAY_WEST), position(RELAY_EAST));
            var pigment = new ItemStack(red, 2);
            recipient.setItemInHand(InteractionHand.OFF_HAND, pigment);
            var hit = new BlockHitResult(Vec3.atCenterOf(RELAY_WEST), Direction.UP, RELAY_WEST, false);
            check(world.getBlockState(RELAY_WEST).useItemOn(pigment, world, recipient, InteractionHand.OFF_HAND, hit)
                    .consumesAction() && pigment.getCount() == 1, "relay applies and consumes one pigment");
            check(west.pigment().item().is(red) && east.pigment().item().is(red), "shared relay network pigment");
            cast(sender, "link/comm/send", zero, StringIota.makeUnchecked("across a relay network"));
            checkLinkCount(recipient, "link/comm/num", 1);
            checkLinkCount(sender, "link/comm/num", 0);
            saveLinkPlayer(sender, aFile);
            saveLinkPlayer(recipient, bFile);
            LOG.info("HEXAL RELAY CAPTURE PASS");
        } else {
            check(west.pigment().item().is(red) && east.pigment().item().is(red), "native block pigment persists");
            check(cast(sender, "link/get", zero).getLast() instanceof Vec3Iota center
                    && BlockPos.containing(center.getVec3()).equals(RELAY_WEST), "saved player-to-relay endpoint");
            check(cast(recipient, "link/comm/read").getLast() instanceof StringIota value
                    && value.getString().equals("across a relay network"), "persisted network delivery");
            cast(recipient, "link/unlink/others", new EntityIota(recipient), position(RELAY_WEST));
            cast(sender, "link/comm/send", zero, StringIota.makeUnchecked("after reload"));
            check(cast(recipient, "link/comm/read").getLast() instanceof StringIota value
                    && value.getString().equals("after reload"), "restored graph carries a new message");
            cast(sender, "link/unlink/others", position(RELAY_WEST), position(RELAY_EAST));
            cast(sender, "link/comm/send", zero, StringIota.makeUnchecked("must stay on this side"));
            checkLinkCount(recipient, "link/comm/num", 0);
            cast(sender, "link/others", position(RELAY_WEST), position(RELAY_EAST));
            world.destroyBlock(RELAY_WEST, true);
            var drops = world.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(Vec3.atCenterOf(RELAY_WEST), 2, 2, 2));
            check(drops.stream().anyMatch(drop -> drop.getItem().is(HexalNative.Companion.getRELAY_ITEM().get())),
                    "original relay self-drop");
            checkLinkCount(sender, "link/num", 0);
            checkLinkCount(recipient, "link/num", 1);
            LOG.info("HEXAL RELAY RESTART PASS");
        }
    }

    private static final Vec3 GATE_TARGET = new Vec3(11.5, 81, 8.5);
    private static final long DUST = MediaConstants.DUST_UNIT;

    private static void verifyGateCodec(GateIota gate, ServerLevel world) {
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), world.registryAccess());
        try {
            IotaType.TYPED_STREAM_CODEC.encode(buffer, gate);
            var restored = (GateIota) IotaType.TYPED_STREAM_CODEC.decode(buffer);
            check(restored.getGateIndex() == gate.getGateIndex()
                    && java.util.Objects.equals(restored.getTarget(), gate.getTarget()) && buffer.readableBytes() == 0,
                    "typed gate stream preserves identity and destination");
        } finally {
            buffer.release();
        }
    }

    private static void verifyLegacyGate(ServerLevel world) {
        var ops = world.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var old = new CompoundTag();
        old.putString("type", "hexal:gate");
        old.putInt("data", 31);
        var drifting = IotaType.TYPED_CODEC.parse(ops, old).getOrThrow();
        check(drifting instanceof GateIota gate && gate.isDrifting() && gate.getGateIndex() == 31,
                "legacy integer drifting iota keeps identity");
        var oldData = new CompoundTag();
        oldData.putInt("index", 32);
        oldData.putByte("target_type", (byte) 1);
        oldData.putDouble("target_x", GATE_TARGET.x);
        oldData.putDouble("target_y", GATE_TARGET.y);
        oldData.putDouble("target_z", GATE_TARGET.z);
        old.put("data", oldData);
        var anchored = IotaType.TYPED_CODEC.parse(ops, old).getOrThrow();
        check(anchored instanceof GateIota gate && gate.getGateIndex() == 32
                && GATE_TARGET.equals(gate.getTargetPos(world)), "legacy location iota keeps destination");
    }

    private static void checkGates(ServerPlayer player, ServerLevel world, Path dir) throws Exception {
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HexItems.STAFF_OAK.get()));
        var battery = ItemMediaHolder.withMedia(new ItemStack(HexItems.BATTERY.get()), 2000 * DUST, 2000 * DUST);
        var batteryItem = (ItemMediaHolder) battery.getItem();
        player.getInventory().setItem(10, battery);
        var capture = dir.resolve("gate-captured.txt");
        var chest = (ChestBlockEntity) world.getBlockEntity(CHEST);
        if (!Files.exists(capture)) {
            verifyLegacyGate(world);
            var gate = (GateIota) cast(player, "gate/make", new Vec3Iota(GATE_TARGET)).getLast();
            check(gate.isLocationAnchored() && GATE_TARGET.equals(gate.getTargetPos(world))
                    && batteryItem.getMedia(battery) == 1680 * DUST, "make pays 320 dust and retains location");
            verifyGateCodec(gate, world);
            var drifting = (GateIota) cast(player, "gate/make", new NullIota()).getLast();
            check(drifting.isDrifting() && drifting.getGateIndex() == gate.getGateIndex() + 1, "drifting has a fresh monotonic ID");
            verifyGateCodec(drifting, world);

            var pig = EntityTypes.PIG.create(world, EntitySpawnReason.COMMAND);
            var start = new Vec3(7.5, 81, 7.5);
            pig.setPos(start);
            check(world.addFreshEntity(pig), "target pig added");
            var target = new EntityIota(pig);
            var rider = EntityTypes.CHICKEN.create(world, EntitySpawnReason.COMMAND);
            rider.setPos(start);
            check(world.addFreshEntity(rider) && rider.startRiding(pig, true, true), "attached real sticky rider");
            var marker = EntityTypes.MARKER.create(world, EntitySpawnReason.COMMAND);
            marker.setPos(start.add(1, 0, 0));
            check(world.addFreshEntity(marker), "immune entity added");
            long beforeImmunity = batteryItem.getMedia(battery);
            cast(player, pattern("gate/mark"), false, gate, new EntityIota(marker));
            check(batteryItem.getMedia(battery) == beforeImmunity
                    && !cast(player, "gate/mark/get", gate, new EntityIota(marker)).getLast().isTruthy(null),
                    "immune entity cannot be marked or charged");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HexItems.STAFF_OAK.get()));
            var entityGate = (GateIota) cast(player, "gate/make", new Vec3Iota(new Vec3(1, 0, 0)), target).getLast();
            check(entityGate.isEntityAnchored() && entityGate.getTargetPos(world).equals(start.add(1, 0, 0)), "entity anchor follows actual entity");
            verifyGateCodec(entityGate, world);
            var other = linkPlayer(world, "GateAnchorDenied", dir.resolve("never-created.dat"));
            long beforeDenied = batteryItem.getMedia(battery);
            cast(player, pattern("gate/make"), false, new Vec3Iota(Vec3.ZERO), new EntityIota(other));
            check(batteryItem.getMedia(battery) == beforeDenied, "foreign player anchor denial charges no media");
            cast(player, pattern("gate/make"), false, new Vec3Iota(new Vec3(98, 0, 0)), target);

            long beforeMark = batteryItem.getMedia(battery);
            cast(player, "gate/mark", gate, target);
            check(batteryItem.getMedia(battery) == beforeMark - 500, "mark pays exactly 0.05 dust");
            cast(player, "gate/mark", gate, target);
            check(cast(player, Arithmetic.ABS, true, gate).getLast().equals(new DoubleIota(1)),
                    "a repeated mark keeps set semantics");
            cast(player, "gate/unmark", gate, target);
            check(cast(player, Arithmetic.ABS, true, gate).getLast().equals(new DoubleIota(0)), "registered unmark removes the mark");
            cast(player, "gate/mark", gate, target);
            check(cast(player, "gate/mark/get", gate, target).getLast().isTruthy(null), "registered mark query");
            cast(player, "gate/mark", drifting, target);
            cast(player, pattern("gate/close"), false, drifting, new Vec3Iota(new Vec3(200, 81, 5)));
            check(cast(player, "gate/mark/get", drifting, target).getLast().isTruthy(null), "range denial keeps marks");
            batteryItem.setMedia(battery, 0);
            cast(player, pattern("gate/close"), false, gate);
            check(pig.position().equals(start) && cast(player, "gate/mark/get", gate, target).getLast().isTruthy(null),
                    "failed payment leaves marked entity and ledger intact");

            var focus = new ItemStack(HexItems.FOCUS.get());
            check(HexAPI.instance().findIotaHolder(focus).writeIota(new ListIota(List.of(gate, drifting, entityGate)), false),
                    "all anchors saved in actual focus");
            chest.setItem(1, focus);
            Files.writeString(capture, pig.getUUID() + "\n" + gate.getGateIndex() + "\n" + entityGate.getGateIndex());
            LOG.info("HEXAL GATE CAPTURE PASS");
        } else {
            var notes = Files.readAllLines(capture);
            var target = world.getEntity(UUID.fromString(notes.getFirst()));
            check(target != null, "marked pig loaded from the saved world");
            var saved = (ListIota) HexAPI.instance().findIotaHolder(chest.getItem(1)).readIota();
            var gate = (GateIota) saved.getList().getFirst();
            var drifting = (GateIota) saved.getList().get(1);
            var entityGate = (GateIota) saved.getList().getLast();
            check(gate.getGateIndex() == Integer.parseInt(notes.get(1)) && GATE_TARGET.equals(gate.getTargetPos(world)),
                    "actual chest focus retains exact gate ID and destination");
            check(cast(player, "gate/mark/get", gate, new EntityIota(target)).getLast().isTruthy(null), "ledger restored mark");
            check(cast(player, "gate/closeable", gate).getLast().isTruthy(null), "anchored gate reports closeable");
            check(target.getPassengers().size() == 1, "sticky passenger restored");
            var rider = target.getPassengers().getFirst();
            long beforeClose = batteryItem.getMedia(battery);
            cast(player, "gate/close", gate);
            check(target.position().equals(GATE_TARGET) && batteryItem.getMedia(battery) == beforeClose - 25000,
                    "paid restored gate moves the pig and costs exactly 2.5 dust");
            check(rider.getVehicle() == target && rider.position().distanceTo(GATE_TARGET) < 2,
                    "unmarked eligible sticky rider moves with the pig");
            check(!cast(player, "gate/mark/get", gate, new EntityIota(target)).getLast().isTruthy(null),
                    "successful close clears the marks");
            check(entityGate.getTargetPos(world).equals(GATE_TARGET.add(1, 0, 0)), "entity anchor tracks restored entity's new position");
            var destination = GATE_TARGET.add(2, 0, 0);
            beforeClose = batteryItem.getMedia(battery);
            cast(player, "gate/close", drifting, new Vec3Iota(destination));
            check(target.position().equals(destination) && batteryItem.getMedia(battery) == beforeClose - 27000,
                    "drifting gate adds the configured exact distance cost");
            target.discard();
            check(!cast(player, "gate/closeable", entityGate).getLast().isTruthy(null), "missing entity anchor is not closeable");
            cast(player, pattern("gate/close"), false, entityGate);
            var next = (GateIota) cast(player, "gate/make", new NullIota()).getLast();
            check(next.getGateIndex() == Integer.parseInt(notes.get(2)) + 1, "saved allocator resumes without reusing IDs");
            LOG.info("HEXAL GATE RESTART PASS");
        }
    }

    private static final BlockPos PROJECTILE_TARGET = new BlockPos(12, 81, 8);
    private static ServerPlayer wispOwner;
    private static ServerPlayer wispReceiver;
    private static TickingWisp cyclicWisp;
    private static TickingWisp depletedWisp;
    private static ProjectileWisp projectileWisp;
    private static TickingWisp mediaSink;
    private static boolean restoredWisp;

    private static PatternIota wispPattern(String id) {
        return new PatternIota(pattern(id));
    }

    private static void prepareWispFixture(ServerLevel world, Path directory) throws Exception {
        var senderFile = directory.resolve("wisp-owner.dat");
        var receiverFile = directory.resolve("wisp-receiver.dat");
        wispOwner = linkPlayer(world, "WispOwner", senderFile);
        wispReceiver = linkPlayer(world, "WispReceiver", receiverFile);
        wispOwner.setPos(5, 81, 5);
        wispReceiver.setPos(6, 81, 5);
        var marker = directory.resolve("wisp-captured.txt");
        restoredWisp = Files.exists(marker);

        if (restoredWisp) {
            var notes = Files.readAllLines(marker);
            cyclicWisp = (TickingWisp) world.getEntity(UUID.fromString(notes.getFirst()));
            check(cyclicWisp != null && cyclicWisp.getCaster() == wispOwner
                    && cyclicWisp.getMedia() > 0 && cyclicWisp.getMedia() <= Long.parseLong(notes.get(1)),
                    "native wisp identity, owner and fuel restored");
            checkLinkCount(wispReceiver, "link/comm/num", 0);
            // This crosses the restored relay graph and awakens the wisp's saved communication trigger.
            cast(wispOwner, "link/comm/send", new DoubleIota(0), StringIota.makeUnchecked("wake"));
            check(cast(wispReceiver, "link/comm/read").getLast() instanceof StringIota wake
                    && wake.getString().equals("wake"), "real MoreIotas wake is relayed through both networks");
            return;
        }

        var escape = new PatternIota(HexPattern.fromAngleString("qqqaw", HexDir.WEST));
        var cyclicProgram = new ListIota(List.of(wispPattern("link/comm/clear"), escape, new DoubleIota(0),
                wispPattern("wisp/self"), wispPattern("link/comm/send"), wispPattern("wisp/trigger/comm")));
        var position = new Vec3(7.5, 82, 7.5);
        cast(wispOwner, "wisp/summon/ticking", cyclicProgram, new Vec3Iota(position), new DoubleIota(12));
        cyclicWisp = world.getEntitiesOfClass(TickingWisp.class, AABB.ofSize(position, 1, 1, 1)).getFirst();
        check(cyclicWisp.getMedia() == 12 * DUST, "registered summon invests actual media");

        cast(wispOwner, "link", position(RELAY_WEST));
        cast(wispReceiver, "link", position(RELAY_EAST));
        cast(wispOwner, "link/others", position(RELAY_WEST), position(RELAY_EAST));
        cast(wispOwner, "link/others", new EntityIota(cyclicWisp), position(RELAY_WEST));
        check(cast(wispOwner, "wisp/owner", new EntityIota(cyclicWisp), new EntityIota(wispOwner)).getLast().isTruthy(null),
                "registered owner query identifies the summoner");
        check(cast(wispOwner, "wisp/hex", new EntityIota(cyclicWisp)).getLast().equals(cyclicProgram), "original program readable by owner");
        cast(wispReceiver, pattern("wisp/hex"), false, new EntityIota(cyclicWisp));
        cast(wispReceiver, pattern("wisp/transfer/others/allow"), false, new EntityIota(cyclicWisp), new DoubleIota(0));
        check(!cyclicWisp.allowsTransfer(cyclicWisp.getLinked(0)), "foreign player cannot alter relay media permission");

        var mediaSinkPosition = new Vec3(9.5, 82, 10.5);
        var waitingProgram = new ListIota(List.of(escape, new DoubleIota(1000), wispPattern("wisp/trigger/tick")));
        cast(wispOwner, "wisp/summon/ticking", waitingProgram, new Vec3Iota(mediaSinkPosition), new DoubleIota(1));
        mediaSink = world.getEntitiesOfClass(TickingWisp.class, AABB.ofSize(mediaSinkPosition, 1, 1, 1)).getFirst();
        cast(wispOwner, "link/others", new EntityIota(mediaSink), position(RELAY_EAST));
        cast(wispOwner, "wisp/transfer/others/allow", new EntityIota(cyclicWisp), new DoubleIota(0));
        cast(wispOwner, "wisp/transfer/others/allow", new EntityIota(mediaSink), new DoubleIota(0));
        check(cyclicWisp.allowsTransfer(cyclicWisp.getLinked(0)) && mediaSink.allowsTransfer(mediaSink.getLinked(0)),
                "registered owner actions allow relay transfer");

        world.setBlockAndUpdate(PROJECTILE_TARGET, Blocks.STONE.defaultBlockState());
        var projectilePosition = new Vec3(9.5, 81.7, 8.5);
        var projectileProgram = new ListIota(List.of(new PatternIota(HexActions.BREAK_BLOCK.value().prototype())));
        cast(wispOwner, "wisp/summon/projectile", projectileProgram, new Vec3Iota(projectilePosition),
                new Vec3Iota(new Vec3(0.9, 0, 0)), new DoubleIota(10));
        projectileWisp = world.getEntitiesOfClass(ProjectileWisp.class, AABB.ofSize(projectilePosition, 1, 1, 1)).getFirst();

        var depletedPosition = new Vec3(3.5, 82, 4.5);
        cast(wispOwner, "wisp/summon/ticking", cyclicProgram, new Vec3Iota(depletedPosition), new DoubleIota(0));
        depletedWisp = world.getEntitiesOfClass(TickingWisp.class, AABB.ofSize(depletedPosition, 1, 1, 1)).getFirst();
    }

    private static void runWisp(ServerTickEvent.Post event, int tick) {
        var dir = FMLPaths.GAMEDIR.get();
        try {
            var world = event.getServer().overworld();
            if (tick == 10) {
                prepareWispFixture(world, dir);
                return;
            }
            checkLinkCount(wispReceiver, "link/comm/num", 1);
            var message = cast(wispReceiver, "link/comm/read").getLast();
            check(message instanceof EntityIota who && who.getEntity(world) == cyclicWisp, "actual WispCastEnv sends one self iota through relays");
            check(cyclicWisp.getMedia() > 0 && cyclicWisp.getMedia() < 12 * DUST, "upkeep or sends debit real wisp fuel");
            if (!restoredWisp) {
                check(depletedWisp.isRemoved(), "empty wisp removed before casting");
                long combined = cyclicWisp.getMedia() + mediaSink.getMedia();
                long upkeep = 2 * (330 + 6 * 255);
                check(mediaSink.getMedia() > DUST && combined == 13 * DUST - upkeep - 100,
                        "positive relay media transfer conserves combined media after upkeep and send: " + combined);
                check(projectileWisp.isRemoved() && world.getBlockState(PROJECTILE_TARGET).isAir(),
                        "actual projectile impact cast broke the targeted block and removed the wisp");
                saveLinkPlayer(wispOwner, dir.resolve("wisp-owner.dat"));
                saveLinkPlayer(wispReceiver, dir.resolve("wisp-receiver.dat"));
                Files.writeString(dir.resolve("wisp-captured.txt"), cyclicWisp.getUUID() + "\n" + cyclicWisp.getMedia());
                LOG.info("HEXAL ORDINARY WISP CAPTURE PASS");
            } else {
                LOG.info("HEXAL ORDINARY WISP RESTART PASS");
            }
            Files.writeString(dir.resolve("acceptance-result.txt"), "PASS " + Files.readString(dir.resolve("expected-token.txt")));
            event.getServer().halt(false);
        } catch (Throwable failure) {
            LOG.error("HEXAL WISP ACCEPTANCE FAIL", failure);
            event.getServer().halt(false);
        }
    }

    private static BlockPos slipwayPos;
    private static ServerPlayer slipwayVisitor;

    private static void runSlipway(ServerTickEvent.Post event, int tick) {
        var world = event.getServer().overworld();
        var dir = FMLPaths.GAMEDIR.get();
        var evidence = dir.resolve("slipway-captured.txt");
        try {
            if (tick == 10) {
                slipwayVisitor = linkPlayer(world, "SlipwayRider", dir.resolve("not-saved.dat"));
                if (Files.exists(evidence)) {
                    var fragments = Files.readAllLines(evidence);
                    slipwayPos = BlockPos.of(Long.parseLong(fragments.getFirst()));
                    var slipway = (BlockEntitySlipway) world.getBlockEntity(slipwayPos);
                    check(slipway != null && slipway.isActive()
                            && slipway.getNextSpawnTick() == Long.parseLong(fragments.get(2)),
                            "active generated block entity and suppression tick restored");
                    var wisp = (WanderingWisp) world.getEntity(UUID.fromString(fragments.get(1)));
                    check(wisp != null && wisp.getStartTick() == Long.parseLong(fragments.get(3)) && wisp.getMedia() > 0,
                            "same age-dependent wandering wisp restored");
                } else {
                    var origin = new BlockPos(5, 26, 5);
                    for (var point : BlockPos.betweenClosed(origin.offset(4,4,4), origin.offset(6,6,6))) {
                        world.setBlock(point, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    var key = ResourceKey.create(Registries.FEATURE, HexalAPI.modLoc("amethyst_slipway_geode"));
                    var placedKey = ResourceKey.create(Registries.PLACED_FEATURE, HexalAPI.modLoc("amethyst_slipway_geode"));
                    check(world.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE).get(placedKey).isPresent(),
                            "original placed geode configuration loads");
                    var feature = world.registryAccess().lookupOrThrow(Registries.FEATURE).getOrThrow(key).value();
                    check(feature.place(world, world.getChunkSource().getGenerator(), RandomSource.create(452), origin),
                            "actual registered geode placement");
                    for (var point : BlockPos.betweenClosed(origin.offset(-16,-16,-16), origin.offset(16,16,16))) {
                        if (!world.getBlockState(point).is(HexalNative.Companion.getSLIPWAY().get())) continue;
                        check(slipwayPos == null, "one generated slipway at chamber centroid");
                        slipwayPos = point.immutable();
                    }
                    check(slipwayPos != null && world.getBlockEntity(slipwayPos) instanceof BlockEntitySlipway slipway
                            && !slipway.isActive(), "generated slipway starts inactive");
                }
                var target = Vec3.atCenterOf(slipwayPos);
                slipwayVisitor.setPos(target.x + 1, target.y, target.z);
                return;
            }

            var slipway = (BlockEntitySlipway) world.getBlockEntity(slipwayPos);
            var wisps = world.getEntitiesOfClass(WanderingWisp.class, AABB.ofSize(Vec3.atCenterOf(slipwayPos), 12, 12, 12));
            check(slipway.isActive() && wisps.size() == 1, "visitor activates slipway and one wandering wisp stays during cooldown");
            var wisp = wisps.getFirst();
            check(slipwayVisitor.startRiding(wisp, true, true) && slipwayVisitor.getVehicle() == wisp,
                    "the native wandering entity supports the rider contract");
            slipwayVisitor.stopRiding();
            if (!Files.exists(evidence)) {
                var until = world.getGameTime() + 200;
                slipway.suppressUntil(until);
                check(slipway.getNextSpawnTick() == until, "native suppressor hook sets actual cooldown");
                Files.writeString(evidence, slipwayPos.asLong() + "\n" + wisp.getUUID() + "\n" + until + "\n" + wisp.getStartTick());
                LOG.info("HEXAL SLIPWAY CAPTURE PASS");
            } else {
                LOG.info("HEXAL SLIPWAY RESTART PASS");
            }
            Files.writeString(dir.resolve("acceptance-result.txt"), "PASS " + Files.readString(dir.resolve("expected-token.txt")));
            event.getServer().halt(false);
        } catch (Throwable failure) {
            LOG.error("HEXAL SLIPWAY ACCEPTANCE FAIL", failure);
            event.getServer().halt(false);
        }
    }

    private static void run(ServerTickEvent.Post event) {
        var dir = FMLPaths.GAMEDIR.get();
        try {
            var world = event.getServer().overworld();
            var player = new ServerPlayer(event.getServer(), world, new GameProfile(PLAYER, "HexalFixture"), ClientInformation.createDefault());
            player.connection = FakePlayerFactory.getMinecraft(world).connection;
            player.connection.markClientLoaded();
            player.setPos(5, 81, 5);
            world.addNewPlayer(player);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HexItems.STAFF_OAK.get()));
            player.getInventory().add(new ItemStack(HexItems.CHARGED_AMETHYST.get(), 64));
            if (dir.getFileName().toString().startsWith("acceptance-server-hexal-gates-")) {
                checkGates(player, world, dir);
            } else {
                boolean restoring = Files.exists(dir.resolve("captured"));
                if (restoring) restart(player, world, dir);
                else capture(player, world, dir);
                checkLinks(world, dir, restoring);
                checkRelay(world, dir, restoring);
            }
            Files.writeString(dir.resolve("acceptance-result.txt"), "PASS " + Files.readString(dir.resolve("expected-token.txt")));
        } catch (Throwable failure) {
            LOG.error("HEXAL ACCEPTANCE FAIL", failure);
        } finally {
            event.getServer().halt(false);
        }
    }
}
