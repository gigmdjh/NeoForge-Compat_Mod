package io.github.gigmdjh.compatmod.event.mca;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

@EventBusSubscriber(modid = "compatmod")
public final class RoyalCharterCraftingHandler {
    private static final String CHARTER_ID = "mcacapitals:royal_charter";
    private static final String VILLAGE_MANAGER = "net.conczin.mca.server.world.data.VillageManager";

    private RoyalCharterCraftingHandler() {
    }

    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!ModList.get().isLoaded("mcacapitals") || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ItemStack stack = event.getCrafting();
        if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(CHARTER_ID)) {
            return;
        }

        ServerLevel level = player.serverLevel();
        Object village = findVillageForPlayer(level, player);
        if (village == null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                    "message.compatmod.royal_charter.no_village"));
            return;
        }

        Integer villageId = invokeInt(village, "getId");
        if (villageId == null) {
            return;
        }

        String villageName = invokeString(village, "getName");
        if (villageName == null || villageName.isBlank()) {
            // 이름 없는 MCA 마을: 칙허장 화면이 "알 수 없는 마을"로 표시하지 않도록 번호로 구분한다.
            villageName = "Village #" + villageId;
        }

        UUID capitalId = findCapitalId(level, villageId);
        if (capitalId == null) {
            com.mojang.logging.LogUtils.getLogger().warn(
                    "[compatmod] Royal charter: no capital record for MCA village {} ('{}'); charter gets no CapitalId",
                    villageId, villageName);
        }

        final String resolvedVillageName = villageName;
        final UUID resolvedCapitalId = capitalId;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (resolvedCapitalId != null) {
                tag.putString("CapitalId", resolvedCapitalId.toString());
            }
            tag.putInt("VillageId", villageId);
            tag.putString("VillageName", resolvedVillageName);
            ListTag candidates = buildCandidates(level, village);
            tag.put("Candidates", candidates);
        });

        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                "message.compatmod.royal_charter.bound", villageName));
    }

    /** 플레이어와 가장 가까운 MCA 마을 (MCA의 VillageManager.findNearestVillage(Entity)) */
    private static Object findVillageForPlayer(ServerLevel level, ServerPlayer player) {
        try {
            Class<?> managerClass = Class.forName(VILLAGE_MANAGER);
            Object manager = managerClass.getMethod("get", ServerLevel.class).invoke(null, level);
            Object result = managerClass.getMethod("findNearestVillage", Entity.class).invoke(manager, player);
            return result instanceof Optional<?> optional ? optional.orElse(null) : null;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private static UUID findCapitalId(ServerLevel level, int villageId) {
        try {
            Class<?> manager = Class.forName("com.majesttyx.mcacapitals.capital.CapitalManager");
            Object capital = null;
            try {
                capital = manager.getMethod("getCapitalByVillageId", ServerLevel.class, Integer.class)
                        .invoke(null, level, villageId);
            } catch (NoSuchMethodException ignored) {
                // 구버전: 레벨 없는 오버로드만 있음
            }
            if (capital == null) {
                capital = manager.getMethod("getCapitalByVillageId", Integer.class).invoke(null, villageId);
            }
            if (capital == null) {
                return null;
            }
            Object id = capital.getClass().getMethod("getCapitalId").invoke(capital);
            return id instanceof UUID uuid ? uuid : null;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private static ListTag buildCandidates(ServerLevel level, Object village) {
        ListTag candidates = new ListTag();
        Object residents = invoke(village, "getResidentsUUIDs");
        Stream<?> stream;
        if (residents instanceof Stream<?> s) {
            stream = s;
        } else if (residents instanceof Collection<?> collection) {
            stream = collection.stream();
        } else {
            return candidates;
        }

        stream
                .filter(UUID.class::isInstance)
                .map(UUID.class::cast)
                .sorted(Comparator.comparing(UUID::toString))
                .forEach(id -> {
                    Entity entity = level.getEntity(id);
                    if (entity == null || !entity.isAlive() || entity.isRemoved()) {
                        return;
                    }
                    CompoundTag candidate = new CompoundTag();
                    candidate.putString("VillagerId", id.toString());
                    candidate.putString("VillagerName", entity.getName().getString());
                    candidates.add(candidate);
                });
        return candidates;
    }

    private static Object invoke(Object target, String methodName) {
        if (target == null) {
            return null;
        }
        try {
            return target.getClass().getMethod(methodName).invoke(target);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private static Integer invokeInt(Object target, String methodName) {
        Object value = invoke(target, methodName);
        return value instanceof Integer number ? number : null;
    }

    private static String invokeString(Object target, String methodName) {
        Object value = invoke(target, methodName);
        return value instanceof String string ? string : null;
    }
}
