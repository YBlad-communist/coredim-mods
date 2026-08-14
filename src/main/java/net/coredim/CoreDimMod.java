package net.coredim;

import net.coredim.enchantment.ModEnchantments;
import net.coredim.sonicboom.PowerCommands;
import net.coredim.sonicboom.PowerManager;
import net.coredim.sonicboom.SonicBoomNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.WrittenBookContentComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.RawFilteredPair;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;

public class CoreDimMod implements ModInitializer {
    public static final String MOD_ID = "coredim";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("[coredim] Инициализация мода ядра");
        CoreBlocks.register();
        CoreDimensions.register();
        ModEnchantments.init();
        SonicBoomNetworking.register();
        PowerManager.load();

        CommandRegistrationCallback.EVENT.register(PowerCommands::register);

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> PowerManager.save());
        ServerTickEvents.END_SERVER_TICK.register(PowerManager::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (handler.getPlayer() != null) {
                PowerManager.onDisconnect(handler.getPlayer().getUuid());
            }
        });

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> {
            ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
            book.set(DataComponentTypes.WRITTEN_BOOK_CONTENT, new WrittenBookContentComponent(
                RawFilteredPair.of("Ядро"),
                "",
                0,
                List.of(
                    RawFilteredPair.of(Text.literal("Дневник исследований\nПрофессор Э. Р. @0р#%т3#\n\nЭкспедиция №1\nДень 1.\n\nМне удалось пробить коренную породу. Это казалось невозможным, но факт есть факт — под верхним миром скрывается нечто грандиозное. Я провалился в пустоту и очнулся в совершенно ином измерении. Назову его «Ядром».")),
                    RawFilteredPair.of(Text.literal("День 1 (продолжение).\n\nПервое, что я почувствовал — жуткий жар. Воздух раскалён, дышать тяжело. Вокруг оранжевое свечение. Я включил фонарь и осмотрелся: стены, пол, потолок — всё из одной и той же светящейся породы. Температура зашкаливает. Пришлось надеть защитный костюм.")),
                    RawFilteredPair.of(Text.literal("День 3.\n\nВсё вокруг состоит из магмы — твёрдой, но светящейся. Она излучает тусклый оранжевый свет и обжигает при касании. Вместо воды здесь лава. Атмосфера раскалённая, воздух переливается от жара. В небе ни звёзд, ни солнца — только тьма. Я назвал этот блок «Ядро-магма».")),
                    RawFilteredPair.of(Text.literal("День 3 (продолжение).\n\nЛава здесь повсюду — целые озёра и реки раскалённой породы. Пришлось строить мосты из обсидиана, чтобы продвигаться дальше. В воздухе то и дело проносятся искры — частицы пламени. Похоже, это особенность измерения. Уровень света низкий, факелы обязательны.")),
                    RawFilteredPair.of(Text.literal("День 7.\n\nИзмерение пусто. Ни растений, ни животных, ни мобов. Абсолютная тишина, нарушаемая лишь шипением лавы и треском огня. Иногда в воздухе проносятся искры — словно сам мир дышит жаром. Это место негостеприимно, но в нём есть своя мрачная красота.")),
                    RawFilteredPair.of(Text.literal("День 7 (продолжение).\n\nЯ провёл несколько часов, изучая окрестности. Никаких признаков жизни. Измерение генерирует только магму и лаву — ни руд, ни гравия, ни песка. Полная моно-структура. Это делает навигацию сложной — все коридоры выглядят одинаково. Пришлось ставить метки.\n\nВажное наблюдение: гравитация здесь настолько сильная, что игнорирует эффекты активированного магнетита. Приборы бесполезны.")),
                    RawFilteredPair.of(Text.literal("День 14.\n\nГлавное открытие: коренная порода в верхнем мире — это не дно, а потолок Ядра. Она поддаётся разрушению, но крайне медленно — 30 секунд на блок. Я разработал зачарование «Бульдозер»: оно ломает bedrock кубом 3×3×3. Прочность инструмента тает на глазах — всего 2 использования.")),
                    RawFilteredPair.of(Text.literal("День 14 (продолжение).\n\nКрафт «Бульдозера» оказался непростым: книга, окружённая восемью блоками обсидиана. После наложения на кирку через наковальню зачарование работает в любом измерении. Это меняет всё — теперь я могу контролировать точку входа в Ядро из верхнего мира.")),
                    RawFilteredPair.of(Text.literal("День 21.\n\nМагма здесь — единственный твёрдый блок. Никаких руд, никаких слоёв породы. Только магма и лава. Внизу слой коренной породы. Я проверил — монстры не появляются из-за свойств самого измерения. Полная изоляция. Идеальное место для исследований.")),
                    RawFilteredPair.of(Text.literal("День 21 (продолжение).\n\nЯ спустился на самое дно Ядра. Там, на глубине, находится слой коренной породы — такой же, как в верхнем мире. Это подтверждает мою теорию: верхний мир и Ядро разделены одним и тем же слоем bedrock. В некоторых местах магма образует неровные выступы и утёсы.")),
                    RawFilteredPair.of(Text.literal("День 30.\n\nПодводя итог: Ядро — пустое, раскалённое измерение из магмы и лавы. Ни мобов, ни руд, ни растений. Только жар, тьма и тишина. Бульдозер позволяет контролировать вход, пробивая bedrock в любом месте. Измерение идеально для базы — никто не помешает.")),
                    RawFilteredPair.of(Text.literal("День 30 (продолжение).\n\nЯ оставляю эту книгу для следующих исследователей. Если вы читаете это — значит вы тоже нашли путь в Ядро. Используйте бульдозер с умом, ставьте метки на пути и всегда носите запас обсидиана. Удачи. Это место хранит ещё много тайн.\n\nКонец записи."))
                ),
                true
            ));
            entries.add(book);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (player.getY() >= -90) continue;
                if (player.getEntityWorld().getRegistryKey() != World.OVERWORLD) continue;
                teleportToCore(server, player);
            }
        });

        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, entity) -> {
            if (world.isClient()) return;
            if (!(player instanceof ServerPlayerEntity serverPlayer)) return;
            if (!state.isOf(Blocks.BEDROCK)) return;
            var entry = world.getRegistryManager()
                    .getOrThrow(RegistryKeys.ENCHANTMENT)
                    .getEntry(ModEnchantments.BULLDOZER_KEY.getValue())
                    .orElse(null);
            if (entry == null || EnchantmentHelper.getLevel(entry, serverPlayer.getMainHandStack()) <= 0) return;

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos extraPos = pos.add(dx, dy, dz);
                        if (world.getBlockState(extraPos).isOf(Blocks.BEDROCK)) {
                            world.breakBlock(extraPos, true, serverPlayer);
                        }
                    }
                }
            }

            ItemStack stack = serverPlayer.getMainHandStack();
            if (!stack.isEmpty()) {
                stack.damage(Math.max(1, stack.getMaxDamage() / 2), serverPlayer, EquipmentSlot.MAINHAND);
            }
        });
    }

    private void teleportToCore(MinecraftServer server, ServerPlayerEntity player) {
        ServerWorld coreWorld = server.getWorld(CoreDimensions.CORE_KEY);
        if (coreWorld == null) {
            LOGGER.warn("[coredim] Мир ядра ещё не создан!");
            return;
        }
        BlockPos.Mutable pos = new BlockPos.Mutable(0, 64, 0);
        while (pos.getY() > 61 && coreWorld.getBlockState(pos).isAir()) {
            pos.move(0, -1, 0);
        }
        double y = pos.getY() + 1.0;
        TeleportTarget target = new TeleportTarget(
            coreWorld, new Vec3d(0.5, y, 0.5), Vec3d.ZERO, 0.0f, 0.0f, TeleportTarget.NO_OP
        );
        player.teleportTo(target);
        player.fallDistance = 0;
        LOGGER.info("[coredim] Игрок {} телепортирован в кор-измерение", player.getName().getString());
    }
}
